package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.StudioTab
import com.example.ui.components.PastelBottomNavBar
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.PdfEditorScreen
import com.example.ui.screens.StatusSaverScreen
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.PastelStudioTheme
import com.example.ui.theme.PureWhiteSurface
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                CreamBackground.toArgb(),
                CreamBackground.toArgb(),
            ),
            navigationBarStyle = SystemBarStyle.light(
                PureWhiteSurface.toArgb(),
                PureWhiteSurface.toArgb(),
            ),
        )
        setContent {
            PastelStudioTheme {
                PastelStudioApp()
            }
        }
    }
}

@Composable
fun PastelStudioApp(
    viewModel: StudioViewModel = viewModel(),
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val statuses by viewModel.statuses.collectAsStateWithLifecycle()
    val grantedFolders by viewModel.grantedFolders.collectAsStateWithLifecycle()
    val isLoadingStatuses by viewModel.isLoadingStatuses.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.statusSearchQuery.collectAsStateWithLifecycle()
    val previewStatusIndex by viewModel.previewStatusIndex.collectAsStateWithLifecycle()
    val pdfState by viewModel.pdfState.collectAsStateWithLifecycle()
    val editorState by viewModel.editorState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // 1. SAF OpenDocumentTree for WhatsApp / WhatsApp Business .Statuses folder
    val statusFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { treeUri ->
        if (treeUri != null) viewModel.onStatusFolderGranted(treeUri)
    }

    // 2. Zero-permission Photo Picker for Status Saver imports
    val statusMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.importMediaUri(uri)
    }

    // 3. Zero-permission Photo Picker for Image Studio photo replacement
    val studioPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.loadPhotoIntoStudio(uri)
    }

    // 4. SAF OpenDocument for opening real PDFs
    val pdfDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.openExternalPdf(uri)
    }

    // 5. SAF CreateDocument for safely exporting flattened annotated PDF copy
    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { destUri ->
        if (destUri != null) viewModel.exportFlattenedPdfToUri(destUri)
    }

    // 6. SAF CreateDocument for "Make PDF" bridge in Image Studio
    val studioMakePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { destUri ->
        if (destUri != null) viewModel.writePendingStudioPdfToUri(destUri)
    }

    // Smooth back navigation from secondary tabs to Home (Status Saver)
    BackHandler(enabled = currentTab != StudioTab.STATUSES && previewStatusIndex == null) {
        viewModel.selectTab(StudioTab.STATUSES)
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground),
        containerColor = CreamBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CocoaInk,
                    contentColor = PureWhiteSurface,
                    shape = RoundedCornerShape(16.dp),
                )
            }
        },
        bottomBar = {
            PastelBottomNavBar(
                currentTab = currentTab,
                onTabSelected = viewModel::selectTab,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            Crossfade(
                targetState = currentTab,
                animationSpec = tween(durationMillis = 220),
                label = "studio_tab_transition",
            ) { tab ->
                when (tab) {
                    StudioTab.STATUSES -> StatusSaverScreen(
                        statuses = statuses,
                        grantedFolders = grantedFolders,
                        isLoading = isLoadingStatuses,
                        selectedFilter = statusFilter,
                        searchQuery = searchQuery,
                        previewStatusIndex = previewStatusIndex,
                        onFilterChange = viewModel::setStatusFilter,
                        onSearchChange = viewModel::setStatusSearchQuery,
                        onToggleSave = viewModel::toggleAndSaveStatus,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onOpenPreviewAtIndex = viewModel::openPreviewAtIndex,
                        onSaveAll = viewModel::saveAllVisibleStatuses,
                        onGrantStatusFolder = { statusFolderPicker.launch(null) },
                        onRemoveStatusFolder = viewModel::removeStatusFolder,
                        onRescanFolders = viewModel::rescanStatusFolders,
                        onImportFromDevice = {
                            statusMediaPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo),
                            )
                        },
                        onShareStatus = viewModel::shareStatus,
                        onEditInStudio = viewModel::editStatusInStudio,
                    )

                    StudioTab.PDF -> PdfEditorScreen(
                        pdfState = pdfState,
                        onToolSelected = viewModel::setPdfTool,
                        onPageSelected = viewModel::setPdfPage,
                        onToggleSearch = viewModel::togglePdfSearch,
                        onSearchQueryChange = viewModel::setPdfSearchQuery,
                        onNextSearchMatch = viewModel::jumpToNextSearchMatch,
                        onToggleBookmark = viewModel::toggleCurrentPageBookmark,
                        onAddStroke = viewModel::addPdfStroke,
                        onAddStickyNote = viewModel::addStickyNote,
                        onMoveStickyNote = viewModel::moveStickyNote,
                        onUpdateStickyNoteText = viewModel::updateStickyNoteText,
                        onDeleteStickyNote = viewModel::deleteStickyNote,
                        onAddStamp = viewModel::addPdfStamp,
                        onSetHighlighterColor = viewModel::setPdfHighlighterColor,
                        onSetHighlighterWidth = viewModel::setPdfHighlighterWidth,
                        onSetPenColor = viewModel::setPdfPenColor,
                        onSetPenWidth = viewModel::setPdfPenWidth,
                        onSetStampType = viewModel::setPdfStampType,
                        onUndo = viewModel::undoPdf,
                        onRedo = viewModel::redoPdf,
                        onDuplicatePage = viewModel::duplicateCurrentPdfPage,
                        onAddBlankPage = viewModel::addBlankPdfPage,
                        onOpenDevicePdf = { pdfDocumentPicker.launch(arrayOf("application/pdf")) },
                        onOpenRecentPdf = viewModel::openExternalPdf,
                        onResetSamplePdf = viewModel::resetToSampleDesignNotes,
                        onExportAnnotatedPdf = {
                            val baseName = pdfState.fileName.removeSuffix(".pdf")
                            pdfExportLauncher.launch("${baseName}_annotated.pdf")
                        },
                        onSharePdf = viewModel::shareFlattenedPdf,
                    )

                    StudioTab.STUDIO -> ImageStudioScreen(
                        state = editorState,
                        onToolSelected = viewModel::setStudioTool,
                        onFilterSelected = viewModel::setPhotoFilter,
                        onCropRatioSelected = viewModel::setCropRatio,
                        onRotate90 = viewModel::rotatePhoto90,
                        onPickPhoto = {
                            studioPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        onAddSticker = viewModel::addSticker,
                        onSelectSticker = viewModel::selectSticker,
                        onTransformSticker = viewModel::transformSticker,
                        onScaleSticker = viewModel::scaleSticker,
                        onRemoveSticker = viewModel::removeSticker,
                        onAddTextLayer = viewModel::addTextLayer,
                        onSelectTextLayer = viewModel::selectTextLayer,
                        onTransformTextLayer = viewModel::transformTextLayer,
                        onRemoveTextLayer = viewModel::removeTextLayer,
                        onClearSelections = viewModel::clearStudioSelections,
                        onSetBrushColor = viewModel::setBrushColor,
                        onSetBrushWidth = viewModel::setBrushWidth,
                        onAddDoodleStroke = viewModel::addDoodleStroke,
                        onClearDoodles = viewModel::clearDoodles,
                        onUndo = viewModel::undoStudio,
                        onRedo = viewModel::redoStudio,
                        onSave = viewModel::saveEditedImage,
                        onMakePdfOpenInEditor = viewModel::prepareAndOpenStudioPdfInEditor,
                        onMakePdfSaveViaPicker = {
                            viewModel.preparePendingStudioPdfBitmap { suggestedName ->
                                studioMakePdfLauncher.launch(suggestedName)
                            }
                        },
                    )
                }
            }
        }
    }
}
