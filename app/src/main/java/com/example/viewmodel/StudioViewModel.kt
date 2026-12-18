package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudioRepository
import com.example.model.CanvasSticker
import com.example.model.CropRatio
import com.example.model.EditorSnapshot
import com.example.model.ImageEditorState
import com.example.model.InkStroke
import com.example.model.MediaKind
import com.example.model.PdfDocumentState
import com.example.model.PdfPageData
import com.example.model.PdfStamp
import com.example.model.PdfTool
import com.example.model.PhotoFilter
import com.example.model.RecentPdfEntry
import com.example.model.StampType
import com.example.model.StatusFilter
import com.example.model.StatusFolderGrant
import com.example.model.StatusItem
import com.example.model.StatusSource
import com.example.model.StickerKind
import com.example.model.StickyNote
import com.example.model.StudioTab
import com.example.model.StudioTool
import com.example.model.TextLayer
import com.example.ui.theme.NoteBlush
import com.example.ui.theme.NoteButter
import com.example.ui.theme.NoteLavender
import com.example.util.MediaExportHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StudioRepository(application)

    private val _currentTab = MutableStateFlow(StudioTab.STATUSES)
    val currentTab: StateFlow<StudioTab> = _currentTab.asStateFlow()

    // Status Saver State
    private val _statuses = MutableStateFlow(repository.initialSampleStatusesSync())
    val statuses: StateFlow<List<StatusItem>> = _statuses.asStateFlow()

    private val _isLoadingStatuses = MutableStateFlow(false)
    val isLoadingStatuses: StateFlow<Boolean> = _isLoadingStatuses.asStateFlow()

    private val _grantedFolders = MutableStateFlow<List<StatusFolderGrant>>(emptyList())
    val grantedFolders: StateFlow<List<StatusFolderGrant>> = _grantedFolders.asStateFlow()

    private val _statusFilter = MutableStateFlow(StatusFilter.ALL)
    val statusFilter: StateFlow<StatusFilter> = _statusFilter.asStateFlow()

    private val _statusSearchQuery = MutableStateFlow("")
    val statusSearchQuery: StateFlow<String> = _statusSearchQuery.asStateFlow()

    private val _previewStatusIndex = MutableStateFlow<Int?>(null)
    val previewStatusIndex: StateFlow<Int?> = _previewStatusIndex.asStateFlow()

    // PDF Editor State
    private val _pdfState = MutableStateFlow(repository.initialDesignNotesPdf())
    val pdfState: StateFlow<PdfDocumentState> = _pdfState.asStateFlow()

    // Image Studio State
    private val _editorState = MutableStateFlow(repository.initialImageEditorState())
    val editorState: StateFlow<ImageEditorState> = _editorState.asStateFlow()

    // Pending bitmap for CreateDocument "Make PDF" bridge from Image Studio
    private var pendingStudioPdfBitmap: Bitmap? = null

    // One-shot feedback events
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 6)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            // Hydrate saved/favorites/bookmarks/recent PDFs from DataStore
            val savedIds = repository.loadSavedIds()
            val favIds = repository.loadFavoriteIds()
            val bookmarks = repository.loadBookmarkedPages()
            val recents = repository.recentPdfsFlow
            val folderUris = repository.getGrantedFolderUris()

            _grantedFolders.value = repository.describeGrantedFolders(folderUris)
            _pdfState.value = repository.initialDesignNotesPdf(bookmarks = bookmarks)

            // Scan any persisted SAF `.Statuses` folders on launch
            refreshAllStatuses(savedIds = savedIds, favIds = favIds)

            launch {
                recents.collect { list ->
                    _pdfState.update { it.copy(recentPdfs = list) }
                }
            }
        }
    }

    fun selectTab(tab: StudioTab) {
        _currentTab.value = tab
    }

    // ==================== STATUS SAVER ACTIONS ====================

    fun setStatusFilter(filter: StatusFilter) {
        _statusFilter.value = filter
    }

    fun setStatusSearchQuery(query: String) {
        _statusSearchQuery.value = query
    }

    fun openPreviewAtIndex(index: Int?) {
        _previewStatusIndex.value = index
    }

    fun onStatusFolderGranted(treeUri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            repository.addGrantedFolderUri(treeUri.toString())
            val uris = repository.getGrantedFolderUris()
            _grantedFolders.value = repository.describeGrantedFolders(uris)
            val addedCount = refreshAllStatuses()
            _messages.tryEmit(
                if (addedCount > 0) "Linked folder — found $addedCount statuses"
                else "Folder linked! No .jpg/.png/.mp4 files found yet.",
            )
        }
    }

    fun removeStatusFolder(uriString: String) {
        viewModelScope.launch {
            repository.removeGrantedFolderUri(uriString)
            _grantedFolders.value = repository.describeGrantedFolders(repository.getGrantedFolderUris())
            refreshAllStatuses()
            _messages.tryEmit("Removed linked folder")
        }
    }

    fun rescanStatusFolders() {
        viewModelScope.launch {
            val count = refreshAllStatuses()
            _messages.tryEmit(if (count > 0) "Refreshed $count statuses" else "Status gallery is up to date")
        }
    }

    private suspend fun refreshAllStatuses(
        savedIds: Set<String>? = null,
        favIds: Set<String>? = null,
    ): Int {
        _isLoadingStatuses.value = true
        return try {
            val saved = savedIds ?: repository.loadSavedIds()
            val favs = favIds ?: repository.loadFavoriteIds()
            val safItems = repository.scanSafStatuses(saved, favs)
            val existingImported = _statuses.value.filter { it.source == StatusSource.IMPORTED_PICKER }
                .map { it.copy(isSaved = it.id in saved, isFavorite = it.id in favs) }
            val sampleItems = repository.loadSampleStatuses()
            _statuses.value = existingImported + safItems + sampleItems
            safItems.size
        } finally {
            _isLoadingStatuses.value = false
        }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch {
            val updated = _statuses.value.map {
                if (it.id == id) it.copy(isFavorite = !it.isFavorite) else it
            }
            _statuses.value = updated
            repository.saveFavoriteIds(updated.filter { it.isFavorite }.map { it.id }.toSet())
        }
    }

    fun toggleAndSaveStatus(item: StatusItem) {
        viewModelScope.launch {
            if (!item.isSaved) {
                val savedUri = MediaExportHelper.saveStatusToMediaStore(getApplication(), item)
                if (savedUri == null) {
                    _messages.tryEmit("Couldn't save status — check file access")
                    return@launch
                }
            }
            val nowSaved = !item.isSaved
            val updated = _statuses.value.map {
                if (it.id == item.id) it.copy(isSaved = nowSaved) else it
            }
            _statuses.value = updated
            repository.saveSavedIds(updated.filter { it.isSaved }.map { it.id }.toSet())
            val destLabel = if (item.kind == MediaKind.VIDEO && item.mimeType.startsWith("video/")) {
                "Movies/PastelStudio/Statuses"
            } else "Pictures/PastelStudio/Statuses"
            _messages.tryEmit(if (nowSaved) "Saved to $destLabel" else "Removed from Saved")
        }
    }

    fun saveAllVisibleStatuses() {
        viewModelScope.launch {
            val unsaved = _statuses.value.filter { !it.isSaved }
            if (unsaved.isEmpty()) {
                _messages.tryEmit("All statuses are already saved")
                return@launch
            }
            _isLoadingStatuses.value = true
            var successCount = 0
            unsaved.forEach { item ->
                if (MediaExportHelper.saveStatusToMediaStore(getApplication(), item) != null) {
                    successCount++
                }
            }
            val updated = _statuses.value.map { it.copy(isSaved = true) }
            _statuses.value = updated
            repository.saveSavedIds(updated.map { it.id }.toSet())
            _isLoadingStatuses.value = false
            _messages.tryEmit("Saved $successCount statuses to your gallery")
        }
    }

    fun importMediaUri(uri: Uri) {
        viewModelScope.launch {
            val id = "imported_${UUID.randomUUID().toString().take(8)}"
            val resolver = getApplication<Application>().contentResolver
            val mime = resolver.getType(uri).orEmpty().ifBlank { "image/jpeg" }
            val isVideo = mime.startsWith("video/")
            val name = MediaExportHelper.queryDisplayName(getApplication(), uri, if (isVideo) "Imported Video" else "Imported Photo")
            val item = StatusItem(
                id = id,
                title = name.substringBeforeLast('.').take(26),
                subtitle = "Imported from device",
                kind = if (isVideo) MediaKind.VIDEO else MediaKind.PHOTO,
                uriString = uri.toString(),
                mimeType = mime,
                isSaved = false,
                isFavorite = false,
                showPlayBadge = isVideo,
                source = StatusSource.IMPORTED_PICKER,
            )
            _statuses.update { listOf(item) + it }
            _messages.tryEmit("Imported into Status Saver")
        }
    }

    fun shareStatus(item: StatusItem) {
        viewModelScope.launch {
            val ok = MediaExportHelper.shareStatusItem(getApplication(), item)
            if (!ok) _messages.tryEmit("Could not prepare media to share")
        }
    }

    fun editStatusInStudio(item: StatusItem) {
        if (item.kind == MediaKind.VIDEO && item.mimeType.startsWith("video/")) {
            _messages.tryEmit("Pick a photo status to edit in Image Studio")
            return
        }
        _previewStatusIndex.value = null
        _editorState.update {
            it.copy(
                sourceDrawableRes = item.drawableRes,
                sourceUriString = item.uriString,
                stickers = emptyList(),
                textLayers = emptyList(),
                strokes = emptyList(),
                filter = PhotoFilter.CREAMY,
                cropRatio = CropRatio.SQUARE,
                rotationDegrees = 0f,
                selectedStickerId = null,
                selectedTextLayerId = null,
                undoStack = emptyList(),
                redoStack = emptyList(),
            )
        }
        _currentTab.value = StudioTab.STUDIO
    }

    // ==================== PDF EDITOR ACTIONS ====================

    fun setPdfTool(tool: PdfTool) {
        _pdfState.update { it.copy(activeTool = tool, selectedNoteId = null) }
    }

    fun setPdfPage(index: Int) {
        _pdfState.update {
            val clamped = index.coerceIn(0, (it.pages.size - 1).coerceAtLeast(0))
            it.copy(currentPageIndex = clamped, selectedNoteId = null)
        }
    }

    fun togglePdfSearch() {
        _pdfState.update {
            if (it.isSearchVisible) {
                it.copy(
                    isSearchVisible = false,
                    searchQuery = "",
                    searchMatchPageIndices = emptyList(),
                    activeSearchMatchIdx = 0,
                )
            } else {
                it.copy(isSearchVisible = true)
            }
        }
    }

    fun setPdfSearchQuery(query: String) {
        _pdfState.update { state ->
            val matches = if (query.isNotBlank()) {
                state.pages.mapIndexedNotNull { idx, p ->
                    val hit = p.searchKeywords.contains(query, ignoreCase = true) ||
                        p.headerLabel.contains(query, ignoreCase = true) ||
                        p.stickyNotes.any { n -> n.text.contains(query, ignoreCase = true) }
                    if (hit) idx else null
                }
            } else emptyList()
            state.copy(
                searchQuery = query,
                searchMatchPageIndices = matches,
                activeSearchMatchIdx = 0,
                currentPageIndex = matches.firstOrNull() ?: state.currentPageIndex,
            )
        }
    }

    fun jumpToNextSearchMatch() {
        _pdfState.update { state ->
            val matches = state.searchMatchPageIndices
            if (matches.isEmpty()) return@update state
            val nextIdx = (state.activeSearchMatchIdx + 1) % matches.size
            state.copy(
                activeSearchMatchIdx = nextIdx,
                currentPageIndex = matches[nextIdx],
            )
        }
    }

    fun toggleCurrentPageBookmark() {
        viewModelScope.launch {
            val state = _pdfState.value
            val updated = state.pages.mapIndexed { idx, p ->
                if (idx == state.currentPageIndex) p.copy(isBookmarked = !p.isBookmarked) else p
            }
            _pdfState.value = state.copy(pages = updated)
            val bookmarks = updated.filter { it.isBookmarked }.map { it.pageNumber }.toSet()
            repository.saveBookmarkedPages(bookmarks)
            val isNowBookmarked = updated.getOrNull(state.currentPageIndex)?.isBookmarked == true
            _messages.tryEmit(if (isNowBookmarked) "Page bookmarked" else "Bookmark removed")
        }
    }

    fun setPdfPenColor(colorLong: Long) {
        _pdfState.update { it.copy(penColorValue = colorLong) }
    }

    fun setPdfPenWidth(widthNorm: Float) {
        _pdfState.update { it.copy(penWidthNorm = widthNorm) }
    }

    fun setPdfHighlighterColor(colorLong: Long) {
        _pdfState.update { it.copy(highlighterColorValue = colorLong) }
    }

    fun setPdfHighlighterWidth(widthNorm: Float) {
        _pdfState.update { it.copy(highlighterWidthNorm = widthNorm) }
    }

    fun setPdfStampType(stampType: StampType) {
        _pdfState.update { it.copy(activeStampType = stampType) }
    }

    fun addPdfStroke(stroke: InkStroke) {
        if (stroke.points.size < 2) return
        mutateCurrentPdfPage { page ->
            page.copy(strokes = page.strokes + stroke)
        }
    }

    fun addStickyNote(
        x: Float,
        y: Float,
        text: String,
        color: Color = listOf(NoteButter, NoteLavender, NoteBlush).random(),
        isPlainText: Boolean = false,
    ) {
        val note = StickyNote(
            id = "note_${UUID.randomUUID().toString().take(6)}",
            x = x.coerceIn(0.16f, 0.84f),
            y = y.coerceIn(0.12f, 0.86f),
            text = text.ifBlank { "New note" },
            backgroundColor = color,
            hasTape = !isPlainText,
            rotationDeg = if (isPlainText) 0f else (-3..3).random().toFloat(),
            isPlainText = isPlainText,
        )
        mutateCurrentPdfPage { page ->
            page.copy(stickyNotes = page.stickyNotes + note)
        }
    }

    fun moveStickyNote(noteId: String, newX: Float, newY: Float) {
        _pdfState.update { state ->
            val updated = state.pages.mapIndexed { i, p ->
                if (i == state.currentPageIndex) {
                    p.copy(
                        stickyNotes = p.stickyNotes.map { n ->
                            if (n.id == noteId) n.copy(
                                x = newX.coerceIn(0.12f, 0.88f),
                                y = newY.coerceIn(0.10f, 0.88f),
                            ) else n
                        },
                    )
                } else p
            }
            state.copy(pages = updated)
        }
    }

    fun updateStickyNoteText(noteId: String, newText: String) {
        mutateCurrentPdfPage { page ->
            page.copy(
                stickyNotes = page.stickyNotes.map { if (it.id == noteId) it.copy(text = newText) else it },
            )
        }
    }

    fun deleteStickyNote(noteId: String) {
        mutateCurrentPdfPage { page ->
            page.copy(stickyNotes = page.stickyNotes.filterNot { it.id == noteId })
        }
    }

    fun addPdfStamp(x: Float, y: Float) {
        val stampType = _pdfState.value.activeStampType
        val color = when (stampType) {
            StampType.HEART -> 0xFFE97E88
            StampType.STAR -> 0xFFF2C65A
            StampType.CHECK -> 0xFF72B59D
            StampType.SPARKLE -> 0xFFA68CE8
        }
        val stamp = PdfStamp(
            id = "stamp_${UUID.randomUUID().toString().take(6)}",
            x = x.coerceIn(0.08f, 0.92f),
            y = y.coerceIn(0.08f, 0.92f),
            type = stampType,
            colorValue = color,
        )
        mutateCurrentPdfPage { page ->
            page.copy(stamps = page.stamps + stamp)
        }
    }

    fun undoPdf() {
        _pdfState.update { state ->
            val idx = state.currentPageIndex
            val curr = state.currentPage ?: return@update state
            val stack = state.pageUndoStacks[idx].orEmpty()
            val prev = stack.lastOrNull() ?: return@update state
            val newUndo = state.pageUndoStacks.toMutableMap().apply { put(idx, stack.dropLast(1)) }
            val newRedo = state.pageRedoStacks.toMutableMap().apply {
                put(idx, (state.pageRedoStacks[idx].orEmpty() + curr).takeLast(25))
            }
            val newPages = state.pages.toMutableList().apply { set(idx, prev) }
            state.copy(pages = newPages, pageUndoStacks = newUndo, pageRedoStacks = newRedo)
        }
    }

    fun redoPdf() {
        _pdfState.update { state ->
            val idx = state.currentPageIndex
            val curr = state.currentPage ?: return@update state
            val stack = state.pageRedoStacks[idx].orEmpty()
            val next = stack.lastOrNull() ?: return@update state
            val newRedo = state.pageRedoStacks.toMutableMap().apply { put(idx, stack.dropLast(1)) }
            val newUndo = state.pageUndoStacks.toMutableMap().apply {
                put(idx, (state.pageUndoStacks[idx].orEmpty() + curr).takeLast(25))
            }
            val newPages = state.pages.toMutableList().apply { set(idx, next) }
            state.copy(pages = newPages, pageUndoStacks = newUndo, pageRedoStacks = newRedo)
        }
    }

    fun duplicateCurrentPdfPage() {
        _pdfState.update { state ->
            val curr = state.currentPage ?: return@update state
            val copyPage = curr.copy(pageNumber = curr.pageNumber + 1)
            val newPages = state.pages.toMutableList().apply {
                add(state.currentPageIndex + 1, copyPage)
            }.mapIndexed { idx, p -> p.copy(pageNumber = idx + 1) }
            state.copy(pages = newPages, currentPageIndex = state.currentPageIndex + 1)
        }
        _messages.tryEmit("Duplicated current page")
    }

    fun addBlankPdfPage() {
        _pdfState.update { state ->
            val newPage = PdfPageData(
                pageNumber = state.pages.size + 1,
                searchKeywords = "blank notes page",
                headerLabel = "Blank Note",
                hasFoldedCorner = true,
            )
            val newPages = state.pages + newPage
            state.copy(pages = newPages, currentPageIndex = newPages.lastIndex)
        }
        _messages.tryEmit("Added blank page")
    }

    fun resetToSampleDesignNotes() {
        viewModelScope.launch {
            val bookmarks = repository.loadBookmarkedPages()
            val recents = _pdfState.value.recentPdfs
            _pdfState.value = repository.initialDesignNotesPdf(bookmarks = bookmarks, recentPdfs = recents)
            _messages.tryEmit("Opened design_notes.pdf")
        }
    }

    fun openExternalPdf(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            _pdfState.update { it.copy(isBusy = true) }
            val count = MediaExportHelper.getPdfPageCount(getApplication(), uri.toString())
            if (count <= 0) {
                _pdfState.update { it.copy(isBusy = false) }
                _messages.tryEmit("Unable to open PDF — file may be protected or unreadable")
                return@launch
            }
            val rawName = MediaExportHelper.queryDisplayName(getApplication(), uri, "document.pdf")
            val finalName = if (rawName.endsWith(".pdf", ignoreCase = true)) rawName else "$rawName.pdf"
            repository.recordRecentPdf(uri.toString(), finalName)
            val recents = _pdfState.value.recentPdfs
            val pages = (0 until count).map { idx ->
                PdfPageData(
                    pageNumber = idx + 1,
                    searchKeywords = "$finalName page ${idx + 1}",
                    headerLabel = "Page ${idx + 1}",
                    isRealPdfPage = true,
                    realPdfPageIndex = idx,
                )
            }
            _pdfState.value = PdfDocumentState(
                id = "ext_${UUID.randomUUID().toString().take(8)}",
                fileName = finalName,
                uriString = uri.toString(),
                pages = pages,
                currentPageIndex = 0,
                activeTool = PdfTool.PEN,
                recentPdfs = (listOf(RecentPdfEntry(uri.toString(), finalName, System.currentTimeMillis())) +
                    recents.filterNot { it.uriString == uri.toString() }).take(10),
                isBusy = false,
            )
            _messages.tryEmit("Opened $finalName ($count pages)")
        }
    }

    fun exportFlattenedPdfToUri(destUri: Uri) {
        viewModelScope.launch {
            _pdfState.update { it.copy(isBusy = true) }
            val ok = MediaExportHelper.exportFlattenedPdfToUri(getApplication(), _pdfState.value, destUri)
            _pdfState.update { it.copy(isBusy = false) }
            _messages.tryEmit(if (ok) "Exported annotated PDF copy safely" else "PDF export failed")
        }
    }

    fun shareFlattenedPdf() {
        viewModelScope.launch {
            _pdfState.update { it.copy(isBusy = true) }
            val file = MediaExportHelper.exportFlattenedPdfToCache(getApplication(), _pdfState.value)
            _pdfState.update { it.copy(isBusy = false) }
            if (file != null) {
                MediaExportHelper.shareFile(getApplication(), file, "application/pdf", "Share Annotated PDF")
            } else {
                _messages.tryEmit("Could not export PDF to share")
            }
        }
    }

    private fun mutateCurrentPdfPage(transform: (PdfPageData) -> PdfPageData) {
        _pdfState.update { state ->
            val idx = state.currentPageIndex
            val curr = state.currentPage ?: return@update state
            val updatedPage = transform(curr)
            val newPages = state.pages.toMutableList().apply { set(idx, updatedPage) }
            val newUndo = state.pageUndoStacks.toMutableMap().apply {
                put(idx, (state.pageUndoStacks[idx].orEmpty() + curr).takeLast(25))
            }
            val newRedo = state.pageRedoStacks.toMutableMap().apply { remove(idx) }
            state.copy(pages = newPages, pageUndoStacks = newUndo, pageRedoStacks = newRedo)
        }
    }

    // ==================== IMAGE STUDIO ACTIONS ====================

    fun setStudioTool(tool: StudioTool) {
        _editorState.update { it.copy(activeTool = tool) }
    }

    fun setPhotoFilter(filter: PhotoFilter) {
        mutateEditor { it.copy(filter = filter) }
    }

    fun setCropRatio(ratio: CropRatio) {
        mutateEditor { it.copy(cropRatio = ratio) }
    }

    fun rotatePhoto90() {
        mutateEditor { it.copy(rotationDegrees = (it.rotationDegrees + 90f) % 360f) }
    }

    fun loadPhotoIntoStudio(uri: Uri) {
        _editorState.update {
            it.copy(
                sourceDrawableRes = null,
                sourceUriString = uri.toString(),
                filter = PhotoFilter.CREAMY,
                stickers = emptyList(),
                textLayers = emptyList(),
                strokes = emptyList(),
                cropRatio = CropRatio.SQUARE,
                rotationDegrees = 0f,
                selectedStickerId = null,
                selectedTextLayerId = null,
                undoStack = emptyList(),
                redoStack = emptyList(),
            )
        }
        _messages.tryEmit("Loaded photo into Image Studio")
    }

    fun clearStudioSelections() {
        _editorState.update { it.copy(selectedStickerId = null, selectedTextLayerId = null) }
    }

    fun addSticker(kind: StickerKind, customText: String? = null, colorValue: Long = 0xFFF5A7B3) {
        val offset = (_editorState.value.stickers.size % 4) * 0.05f
        val sticker = CanvasSticker(
            id = "st_${UUID.randomUUID().toString().take(6)}",
            kind = kind,
            x = (0.45f + offset).coerceIn(0.2f, 0.8f),
            y = (0.38f + offset).coerceIn(0.2f, 0.8f),
            scale = 1f,
            rotationDeg = (-6..6).random().toFloat(),
            customText = customText,
            colorValue = colorValue,
        )
        mutateEditor {
            it.copy(stickers = it.stickers + sticker, selectedStickerId = sticker.id, selectedTextLayerId = null)
        }
    }

    fun selectSticker(id: String?) {
        _editorState.update { it.copy(selectedStickerId = id, selectedTextLayerId = null) }
    }

    fun transformSticker(id: String, dxNorm: Float, dyNorm: Float, zoomFactor: Float, rotDeltaDeg: Float) {
        _editorState.update { state ->
            state.copy(
                stickers = state.stickers.map {
                    if (it.id == id) it.copy(
                        x = (it.x + dxNorm).coerceIn(0.08f, 0.92f),
                        y = (it.y + dyNorm).coerceIn(0.08f, 0.92f),
                        scale = (it.scale * zoomFactor).coerceIn(0.45f, 2.2f),
                        rotationDeg = it.rotationDeg + rotDeltaDeg,
                    ) else it
                },
            )
        }
    }

    fun scaleSticker(id: String, delta: Float) {
        mutateEditor { state ->
            state.copy(
                stickers = state.stickers.map {
                    if (it.id == id) it.copy(scale = (it.scale + delta).coerceIn(0.45f, 2.2f)) else it
                },
            )
        }
    }

    fun removeSticker(id: String) {
        mutateEditor { state ->
            state.copy(stickers = state.stickers.filterNot { it.id == id }, selectedStickerId = null)
        }
    }

    // Dedicated TextLayer CRUD + pinch/rotate/drag
    fun addTextLayer(text: String, colorValue: Long, hasPillBg: Boolean, isHandwritten: Boolean) {
        val offset = (_editorState.value.textLayers.size % 3) * 0.05f
        val layer = TextLayer(
            id = "txt_${UUID.randomUUID().toString().take(6)}",
            text = text.ifBlank { "Sweet Day" },
            x = (0.50f + offset).coerceIn(0.2f, 0.8f),
            y = (0.34f + offset).coerceIn(0.2f, 0.8f),
            scale = 1f,
            rotationDeg = 0f,
            colorValue = colorValue,
            hasPillBackground = hasPillBg,
            isHandwritten = isHandwritten,
        )
        mutateEditor {
            it.copy(
                textLayers = it.textLayers + layer,
                selectedTextLayerId = layer.id,
                selectedStickerId = null,
            )
        }
    }

    fun selectTextLayer(id: String?) {
        _editorState.update { it.copy(selectedTextLayerId = id, selectedStickerId = null) }
    }

    fun transformTextLayer(id: String, dxNorm: Float, dyNorm: Float, zoomFactor: Float, rotDeltaDeg: Float) {
        _editorState.update { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == id) it.copy(
                        x = (it.x + dxNorm).coerceIn(0.08f, 0.92f),
                        y = (it.y + dyNorm).coerceIn(0.08f, 0.92f),
                        scale = (it.scale * zoomFactor).coerceIn(0.55f, 2.3f),
                        rotationDeg = it.rotationDeg + rotDeltaDeg,
                    ) else it
                },
            )
        }
    }

    fun updateTextLayer(id: String, newText: String, colorValue: Long) {
        mutateEditor { state ->
            state.copy(
                textLayers = state.textLayers.map {
                    if (it.id == id) it.copy(text = newText, colorValue = colorValue) else it
                },
            )
        }
    }

    fun removeTextLayer(id: String) {
        mutateEditor { state ->
            state.copy(textLayers = state.textLayers.filterNot { it.id == id }, selectedTextLayerId = null)
        }
    }

    fun setBrushColor(colorValue: Long) {
        _editorState.update { it.copy(brushColorValue = colorValue) }
    }

    fun setBrushWidth(widthNorm: Float) {
        _editorState.update { it.copy(brushWidthNorm = widthNorm) }
    }

    fun addDoodleStroke(stroke: InkStroke) {
        if (stroke.points.size < 2) return
        mutateEditor { it.copy(strokes = it.strokes + stroke) }
    }

    fun clearDoodles() {
        if (_editorState.value.strokes.isEmpty()) return
        mutateEditor { it.copy(strokes = emptyList()) }
    }

    fun undoStudio() {
        _editorState.update { state ->
            val prev = state.undoStack.lastOrNull() ?: return@update state
            state.copy(
                filter = prev.filter,
                cropRatio = prev.cropRatio,
                rotationDegrees = prev.rotationDegrees,
                stickers = prev.stickers,
                textLayers = prev.textLayers,
                strokes = prev.strokes,
                selectedStickerId = null,
                selectedTextLayerId = null,
                undoStack = state.undoStack.dropLast(1),
                redoStack = state.redoStack + listOf(state.toSnapshot()),
            )
        }
    }

    fun redoStudio() {
        _editorState.update { state ->
            val next = state.redoStack.lastOrNull() ?: return@update state
            state.copy(
                filter = next.filter,
                cropRatio = next.cropRatio,
                rotationDegrees = next.rotationDegrees,
                stickers = next.stickers,
                textLayers = next.textLayers,
                strokes = next.strokes,
                selectedStickerId = null,
                selectedTextLayerId = null,
                undoStack = state.undoStack + listOf(state.toSnapshot()),
                redoStack = state.redoStack.dropLast(1),
            )
        }
    }

    fun saveEditedImage() {
        viewModelScope.launch {
            _editorState.update { it.copy(isProcessing = true) }
            val rendered = MediaExportHelper.renderEditedBitmap(getApplication(), _editorState.value)
            val savedPath = if (rendered != null) {
                MediaExportHelper.saveBitmapToGallery(
                    getApplication(),
                    rendered,
                    "PastelStudio_Edit",
                    subFolder = "PastelStudio/Edits",
                )
            } else null
            _editorState.update { it.copy(isProcessing = false) }
            _messages.tryEmit(
                if (savedPath != null) "Saved to Pictures/PastelStudio/Edits"
                else "Save failed. Please try again.",
            )
        }
    }

    fun prepareAndOpenStudioPdfInEditor() {
        viewModelScope.launch {
            _editorState.update { it.copy(isProcessing = true) }
            val rendered = MediaExportHelper.renderEditedBitmap(getApplication(), _editorState.value)
            if (rendered == null) {
                _editorState.update { it.copy(isProcessing = false) }
                _messages.tryEmit("Could not render image for PDF")
                return@launch
            }
            val baseName = "pastel_studio_${System.currentTimeMillis() % 10000}"
            val pdfFile = MediaExportHelper.saveBitmapAsPdfFile(getApplication(), rendered, baseName)
            _editorState.update { it.copy(isProcessing = false) }
            if (pdfFile != null) {
                val newPage = PdfPageData(
                    pageNumber = 1,
                    searchKeywords = "$baseName image studio photo pdf",
                    headerLabel = "Image Studio Export",
                    isRealPdfPage = true,
                    realPdfPageIndex = 0,
                )
                _pdfState.value = PdfDocumentState(
                    id = "gen_$baseName",
                    fileName = "$baseName.pdf",
                    internalFilePath = pdfFile.absolutePath,
                    pages = listOf(newPage),
                    currentPageIndex = 0,
                    activeTool = PdfTool.PEN,
                    recentPdfs = _pdfState.value.recentPdfs,
                )
                _currentTab.value = StudioTab.PDF
                _messages.tryEmit("Opened $baseName.pdf in PDF Editor")
            } else {
                _messages.tryEmit("Failed to create PDF")
            }
        }
    }

    fun preparePendingStudioPdfBitmap(onReady: (String) -> Unit) {
        viewModelScope.launch {
            _editorState.update { it.copy(isProcessing = true) }
            val rendered = MediaExportHelper.renderEditedBitmap(getApplication(), _editorState.value)
            _editorState.update { it.copy(isProcessing = false) }
            if (rendered != null) {
                pendingStudioPdfBitmap = rendered
                onReady("pastel_studio_${System.currentTimeMillis() % 10000}.pdf")
            } else {
                _messages.tryEmit("Could not render image for PDF")
            }
        }
    }

    fun writePendingStudioPdfToUri(destUri: Uri) {
        val bmp = pendingStudioPdfBitmap ?: return
        viewModelScope.launch {
            _editorState.update { it.copy(isProcessing = true) }
            val ok = MediaExportHelper.writeBitmapPdfToUri(getApplication(), bmp, destUri)
            pendingStudioPdfBitmap = null
            _editorState.update { it.copy(isProcessing = false) }
            _messages.tryEmit(if (ok) "Saved PDF successfully!" else "Could not write PDF file")
        }
    }

    private fun mutateEditor(transform: (ImageEditorState) -> ImageEditorState) {
        _editorState.update { state ->
            val snap = state.toSnapshot()
            transform(state).copy(
                undoStack = (state.undoStack + listOf(snap)).takeLast(25),
                redoStack = emptyList(),
            )
        }
    }

    private fun ImageEditorState.toSnapshot() = EditorSnapshot(
        filter = filter,
        cropRatio = cropRatio,
        rotationDegrees = rotationDegrees,
        stickers = stickers,
        textLayers = textLayers,
        strokes = strokes,
    )
}
