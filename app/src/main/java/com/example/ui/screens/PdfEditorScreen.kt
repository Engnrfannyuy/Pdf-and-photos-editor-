package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.InkStroke
import com.example.model.NormPoint
import com.example.model.PdfDocumentState
import com.example.model.PdfPageData
import com.example.model.PdfTool
import com.example.model.StampType
import com.example.model.StickyNote
import com.example.ui.components.RubberStampIcon
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCanvas
import com.example.ui.theme.BlushPill
import com.example.ui.theme.BlushPillStrong
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.DocLineGray
import com.example.ui.theme.DocLineLight
import com.example.ui.theme.HairlineWarm
import com.example.ui.theme.HighlightMint
import com.example.ui.theme.HighlightPink
import com.example.ui.theme.HighlightYellow
import com.example.ui.theme.NoteBlush
import com.example.ui.theme.NoteButter
import com.example.ui.theme.NoteInk
import com.example.ui.theme.NoteLavender
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SoftTaupe
import com.example.ui.theme.TapeBeige
import com.example.ui.theme.WarmTaupe
import com.example.util.MediaExportHelper
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfEditorScreen(
    pdfState: PdfDocumentState,
    onToolSelected: (PdfTool) -> Unit,
    onPageSelected: (Int) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onNextSearchMatch: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAddStroke: (InkStroke) -> Unit,
    onAddStickyNote: (Float, Float, String, Color, Boolean) -> Unit,
    onMoveStickyNote: (String, Float, Float) -> Unit,
    onUpdateStickyNoteText: (String, String) -> Unit,
    onDeleteStickyNote: (String) -> Unit,
    onAddStamp: (Float, Float) -> Unit,
    onSetHighlighterColor: (Long) -> Unit,
    onSetHighlighterWidth: (Float) -> Unit,
    onSetPenColor: (Long) -> Unit,
    onSetPenWidth: (Float) -> Unit,
    onSetStampType: (StampType) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDuplicatePage: () -> Unit,
    onAddBlankPage: () -> Unit,
    onOpenDevicePdf: () -> Unit,
    onOpenRecentPdf: (Uri) -> Unit,
    onResetSamplePdf: () -> Unit,
    onExportAnnotatedPdf: () -> Unit,
    onSharePdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentPage = pdfState.currentPage
    var editingNote by remember { mutableStateOf<StickyNote?>(null) }
    var pendingNewNotePos by remember { mutableStateOf<NormPoint?>(null) }
    var showPageOptionsSheet by remember { mutableStateOf(false) }
    var showOverviewSheet by remember { mutableStateOf(false) }

    // Zoom & pan state for active PDF page
    var pageZoom by remember(pdfState.currentPageIndex, pdfState.id) { mutableFloatStateOf(1f) }
    var pagePanX by remember(pdfState.currentPageIndex, pdfState.id) { mutableFloatStateOf(0f) }
    var pagePanY by remember(pdfState.currentPageIndex, pdfState.id) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BlushCanvas),
    ) {
        // Clean White PDF Top Bar
        Surface(
            color = CreamBackground,
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showOverviewSheet = true }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = CocoaInk,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = pdfState.fileName,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                ),
                                color = CocoaInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Page ${pdfState.currentPageIndex + 1} of ${pdfState.pages.size.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = WarmTaupe,
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleSearch,
                        modifier = Modifier.testTag("pdf_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.cd_search),
                            tint = CocoaInk,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("pdf_bookmark_button"),
                    ) {
                        val bookmarked = currentPage?.isBookmarked == true
                        Icon(
                            imageVector = if (bookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_bookmark),
                            tint = if (bookmarked) Color(0xFFD8847F) else CocoaInk,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                AnimatedVisibility(visible = pdfState.isSearchVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .height(42.dp)
                            .clip(RoundedCornerShape(21.dp))
                            .background(PureWhiteSurface)
                            .border(1.dp, HairlineWarm, RoundedCornerShape(21.dp))
                            .padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = null, tint = WarmTaupe, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = pdfState.searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = CocoaInk),
                            cursorBrush = SolidColor(CocoaInk),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (pdfState.searchQuery.isEmpty()) {
                                    Text("Search notes or page text...", style = MaterialTheme.typography.bodyMedium, color = WarmTaupe)
                                }
                                inner()
                            },
                        )
                        if (pdfState.searchMatchPageIndices.isNotEmpty()) {
                            Text(
                                text = "${pdfState.activeSearchMatchIdx + 1}/${pdfState.searchMatchPageIndices.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmTaupe,
                                modifier = Modifier.padding(end = 2.dp),
                            )
                            IconButton(onClick = onNextSearchMatch) {
                                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next match", tint = CocoaInk, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = onToggleSearch) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close), tint = WarmTaupe, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                AnimatedVisibility(visible = pdfState.isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = BlushBorder,
                        trackColor = BlushCanvas,
                    )
                }
            }
        }

        // Main Blush Workspace holding PDF Page Card + Floating Toolbar
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BlushCanvas),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Centered Zoomable PDF Page Card
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (currentPage != null) {
                        PdfPageSheet(
                            page = currentPage,
                            pdfUriString = pdfState.uriString,
                            pdfInternalPath = pdfState.internalFilePath,
                            activeTool = pdfState.activeTool,
                            penColorValue = pdfState.penColorValue,
                            penWidthNorm = pdfState.penWidthNorm,
                            highlighterColorValue = pdfState.highlighterColorValue,
                            highlighterWidthNorm = pdfState.highlighterWidthNorm,
                            zoomScale = pageZoom,
                            panX = pagePanX,
                            panY = pagePanY,
                            onZoomPan = { z, px, py ->
                                pageZoom = z
                                pagePanX = px
                                pagePanY = py
                            },
                            onAddStroke = onAddStroke,
                            onTapToAddNote = { pt -> pendingNewNotePos = pt },
                            onTapToAddStamp = { pt -> onAddStamp(pt.x, pt.y) },
                            onNoteMoved = onMoveStickyNote,
                            onNoteClicked = { note -> editingNote = note },
                            modifier = Modifier
                                .fillMaxHeight(0.96f)
                                .aspectRatio(0.74f),
                        )
                    }

                    // Reset zoom chip when zoomed in
                    androidx.compose.animation.AnimatedVisibility(
                        visible = pageZoom > 1.06f,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhiteSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, BlushBorder),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    pageZoom = 1f
                                    pagePanX = 0f
                                    pagePanY = 0f
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.ZoomOutMap, contentDescription = "Reset zoom", tint = CocoaInk, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("${(pageZoom * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = CocoaInk)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Contextual swatch & thickness pill for Pen / Highlighter / Stamp
                AnimatedVisibility(
                    visible = pdfState.activeTool == PdfTool.PEN ||
                        pdfState.activeTool == PdfTool.HIGHLIGHTER ||
                        pdfState.activeTool == PdfTool.STAMP,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PureWhiteSurface,
                        border = BorderStroke(1.dp, HairlineWarm),
                        shadowElevation = 2.dp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        when (pdfState.activeTool) {
                            PdfTool.PEN -> Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    0xFF5C4B49 to Color(0xFF5C4B49),
                                    0xFFD97D86 to Color(0xFFD97D86),
                                    0xFF6EA994 to Color(0xFF6EA994),
                                    0xFF8C7AB8 to Color(0xFF8C7AB8),
                                ).forEach { (hex, col) ->
                                    val sel = pdfState.penColorValue == hex
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable { onSetPenColor(hex) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (sel) 22.dp else 17.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(if (sel) 2.dp else 1.dp, if (sel) CocoaInk else HairlineWarm, CircleShape),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                listOf(0.005f to 5.dp, 0.008f to 8.dp, 0.014f to 12.dp).forEach { (wNorm, dot) ->
                                    val sel = pdfState.penWidthNorm == wNorm
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (sel) BlushPill else Color.Transparent)
                                            .clickable { onSetPenWidth(wNorm) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(modifier = Modifier.size(dot).clip(CircleShape).background(CocoaInk))
                                    }
                                }
                            }
                            PdfTool.HIGHLIGHTER -> Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    0x99F8E68C to HighlightYellow,
                                    0x99F7C2C7 to HighlightPink,
                                    0x99C4E1D6 to HighlightMint,
                                ).forEach { (hex, col) ->
                                    val sel = pdfState.highlighterColorValue == hex
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable { onSetHighlighterColor(hex) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (sel) 24.dp else 19.dp)
                                                .clip(CircleShape)
                                                .background(col)
                                                .border(if (sel) 2.dp else 1.dp, if (sel) CocoaInk else HairlineWarm, CircleShape),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                listOf(0.030f to 8.dp, 0.044f to 12.dp, 0.062f to 16.dp).forEach { (wNorm, dot) ->
                                    val sel = pdfState.highlighterWidthNorm == wNorm
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (sel) BlushPill else Color.Transparent)
                                            .clickable { onSetHighlighterWidth(wNorm) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(modifier = Modifier.size(width = dot, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(CocoaInk))
                                    }
                                }
                            }
                            else -> Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StampType.entries.forEach { st ->
                                    val sel = pdfState.activeStampType == st
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (sel) BlushPill else Color.Transparent)
                                            .clickable { onSetStampType(st) }
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = st.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                            color = CocoaInk,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Rounded White Annotation Toolbar Pill (exact 7 icons left-to-right!)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhiteSurface,
                    border = BorderStroke(1.dp, HairlineWarm),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("pdf_toolbar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PdfToolButton(
                            selected = pdfState.activeTool == PdfTool.PEN,
                            onClick = { onToolSelected(PdfTool.PEN) },
                            testTag = "pdf_tool_pen",
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.cd_tool_pen), tint = CocoaInk, modifier = Modifier.size(20.dp))
                        }
                        PdfToolButton(
                            selected = pdfState.activeTool == PdfTool.HIGHLIGHTER,
                            onClick = { onToolSelected(PdfTool.HIGHLIGHTER) },
                            testTag = "pdf_tool_highlighter",
                        ) {
                            Icon(Icons.Outlined.Draw, contentDescription = stringResource(R.string.cd_tool_highlighter), tint = CocoaInk, modifier = Modifier.size(20.dp))
                        }
                        PdfToolButton(
                            selected = pdfState.activeTool == PdfTool.TEXT,
                            onClick = { onToolSelected(PdfTool.TEXT) },
                            testTag = "pdf_tool_text",
                        ) {
                            Text(
                                text = "T",
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 22.sp,
                                color = CocoaInk,
                            )
                        }
                        PdfToolButton(
                            selected = pdfState.activeTool == PdfTool.STAMP,
                            onClick = { onToolSelected(PdfTool.STAMP) },
                            testTag = "pdf_tool_stamp",
                        ) {
                            RubberStampIcon(tint = CocoaInk)
                        }
                        IconButton(
                            onClick = onUndo,
                            enabled = pdfState.canUndoCurrentPage,
                            modifier = Modifier.testTag("pdf_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Undo,
                                contentDescription = stringResource(R.string.cd_undo),
                                tint = if (pdfState.canUndoCurrentPage) CocoaInk else SoftTaupe,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = pdfState.canRedoCurrentPage,
                            modifier = Modifier.testTag("pdf_redo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Redo,
                                contentDescription = stringResource(R.string.cd_redo),
                                tint = if (pdfState.canRedoCurrentPage) CocoaInk else SoftTaupe,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = { showPageOptionsSheet = true },
                            modifier = Modifier.testTag("pdf_page_options_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = stringResource(R.string.cd_page_actions),
                                tint = CocoaInk,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bottom Page Thumbnail Strip
        Surface(
            color = PureWhiteSurface,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HairlineWarm),
                )
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 50.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CreamBackground)
                                .border(1.dp, HairlineWarm, RoundedCornerShape(8.dp))
                                .clickable { showOverviewSheet = true }
                                .testTag("pdf_overview_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.FormatAlignLeft,
                                contentDescription = stringResource(R.string.cd_page_overview),
                                tint = WarmTaupe,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    itemsIndexed(pdfState.pages) { idx, page ->
                        val isSelected = idx == pdfState.currentPageIndex
                        PdfPageThumbnail(
                            page = page,
                            pdfUriString = pdfState.uriString,
                            pdfInternalPath = pdfState.internalFilePath,
                            isSelected = isSelected,
                            onClick = { onPageSelected(idx) },
                        )
                    }
                }
            }
        }
    }

    // Add New Sticky Note or Plain Text Annotation Dialog
    val newNotePos = pendingNewNotePos
    if (newNotePos != null) {
        var noteText by remember { mutableStateOf("") }
        var noteColor by remember { mutableStateOf(NoteButter) }
        var asPlainText by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { pendingNewNotePos = null },
            containerColor = CreamBackground,
            title = { Text("Add Page Annotation", color = CocoaInk) },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !asPlainText,
                            onClick = { asPlainText = false },
                            label = { Text("Sticky Note") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlushPill),
                        )
                        FilterChip(
                            selected = asPlainText,
                            onClick = { asPlainText = true },
                            label = { Text("Plain Text") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlushPill),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = { Text("Write a cozy note...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )
                    if (!asPlainText) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(NoteLavender, NoteButter, NoteBlush).forEach { col ->
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            if (noteColor == col) 2.5.dp else 1.dp,
                                            if (noteColor == col) CocoaInk else HairlineWarm,
                                            CircleShape,
                                        )
                                        .clickable { noteColor = col },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddStickyNote(newNotePos.x, newNotePos.y, noteText.ifBlank { "New note" }, noteColor, asPlainText)
                        pendingNewNotePos = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { pendingNewNotePos = null }) {
                    Text("Cancel", color = WarmTaupe)
                }
            },
        )
    }

    // Edit Existing Sticky Note Dialog
    val activeEdit = editingNote
    if (activeEdit != null) {
        var text by remember(activeEdit.id) { mutableStateOf(activeEdit.text) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            containerColor = CreamBackground,
            title = { Text("Edit Annotation", color = CocoaInk) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStickyNoteText(activeEdit.id, text)
                        editingNote = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeleteStickyNote(activeEdit.id)
                        editingNote = null
                    },
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = WarmTaupe, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete", color = WarmTaupe)
                }
            },
        )
    }

    // Safe Export & Page Options Bottom Sheet
    if (showPageOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPageOptionsSheet = false },
            containerColor = CreamBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text("Save & Page Options", style = MaterialTheme.typography.titleMedium, color = CocoaInk)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Flattens all drawings, highlights, sticky notes & stamps onto a brand-new PDF copy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarmTaupe,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        showPageOptionsSheet = false
                        onExportAnnotatedPdf()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pdf_export_copy_button"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                ) {
                    Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Annotated Copy", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        showPageOptionsSheet = false
                        onSharePdf()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, BlushBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Flattened PDF")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showPageOptionsSheet = false
                            onDuplicatePage()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, HairlineWarm),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Duplicate", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            showPageOptionsSheet = false
                            onAddBlankPage()
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, HairlineWarm),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                    ) {
                        Icon(Icons.Outlined.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Blank Page", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }

    // Overview, Recent PDFs & Bookmarks Sheet
    if (showOverviewSheet) {
        ModalBottomSheet(
            onDismissRequest = { showOverviewSheet = false },
            containerColor = CreamBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text("Documents & Bookmarks", style = MaterialTheme.typography.titleMedium, color = CocoaInk)
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        showOverviewSheet = false
                        onOpenDevicePdf()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open PDF from Device", fontWeight = FontWeight.Bold)
                }
                if (pdfState.id != "doc_design_notes") {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showOverviewSheet = false
                            onResetSamplePdf()
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, BlushBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                    ) {
                        Text("Return to design_notes.pdf")
                    }
                }
                if (pdfState.recentPdfs.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Recent PDFs", style = MaterialTheme.typography.labelLarge, color = WarmTaupe)
                    Spacer(modifier = Modifier.height(4.dp))
                    pdfState.recentPdfs.take(4).forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onOpenRecentPdf(Uri.parse(entry.uriString))
                                    showOverviewSheet = false
                                }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.History, contentDescription = null, tint = WarmTaupe, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(entry.fileName, style = MaterialTheme.typography.bodyMedium, color = CocoaInk, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                val bookmarked = pdfState.pages.withIndex().filter { it.value.isBookmarked }
                if (bookmarked.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Bookmarked Pages", style = MaterialTheme.typography.labelLarge, color = WarmTaupe)
                    Spacer(modifier = Modifier.height(4.dp))
                    bookmarked.forEach { (idx, pg) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onPageSelected(idx)
                                    showOverviewSheet = false
                                }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = Color(0xFFD8847F), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Page ${pg.pageNumber} — ${pg.headerLabel}", style = MaterialTheme.typography.bodyMedium, color = CocoaInk)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun PdfToolButton(
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable { onClick() }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (selected) BlushPill else Color.Transparent)
                .border(
                    width = if (selected) 1.dp else 0.dp,
                    color = if (selected) BlushBorder else Color.Transparent,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun PdfPageSheet(
    page: PdfPageData,
    pdfUriString: String?,
    pdfInternalPath: String?,
    activeTool: PdfTool,
    penColorValue: Long,
    penWidthNorm: Float,
    highlighterColorValue: Long,
    highlighterWidthNorm: Float,
    zoomScale: Float,
    panX: Float,
    panY: Float,
    onZoomPan: (Float, Float, Float) -> Unit,
    onAddStroke: (InkStroke) -> Unit,
    onTapToAddNote: (NormPoint) -> Unit,
    onTapToAddStamp: (NormPoint) -> Unit,
    onNoteMoved: (String, Float, Float) -> Unit,
    onNoteClicked: (StickyNote) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val realPageBitmap by produceState<Bitmap?>(
        initialValue = null,
        key1 = page.isRealPdfPage,
        key2 = page.realPdfPageIndex,
        key3 = pdfInternalPath ?: pdfUriString,
    ) {
        value = if (page.isRealPdfPage) {
            MediaExportHelper.renderPdfPageBitmap(
                context = context,
                uriString = pdfUriString,
                internalFilePath = pdfInternalPath,
                pageIndex = page.realPdfPageIndex,
            )
        } else null
    }

    val livePoints = remember { mutableStateListOf<NormPoint>() }

    BoxWithConstraints(
        modifier = modifier
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panX
                translationY = panY
            }
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(16.dp), ambientColor = CocoaInk.copy(alpha = 0.08f))
            .clip(RoundedCornerShape(16.dp))
            .background(PureWhiteSurface)
            .pointerInput(activeTool, page.pageNumber) {
                if (activeTool == PdfTool.TEXT || activeTool == PdfTool.STAMP) {
                    detectTapGestures { pos ->
                        val nx = (pos.x / size.width).coerceIn(0f, 1f)
                        val ny = (pos.y / size.height).coerceIn(0f, 1f)
                        if (activeTool == PdfTool.TEXT) onTapToAddNote(NormPoint(nx, ny))
                        else onTapToAddStamp(NormPoint(nx, ny))
                    }
                }
            }
            .pointerInput(activeTool, zoomScale) {
                // Two-finger pinch zoom & pan when not actively drawing single finger
                if (activeTool == PdfTool.NONE || activeTool == PdfTool.TEXT || activeTool == PdfTool.STAMP) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newZoom = (zoomScale * zoom).coerceIn(1f, 3.2f)
                        if (newZoom > 1f) {
                            onZoomPan(newZoom, (panX + pan.x).coerceIn(-360f, 360f), (panY + pan.y).coerceIn(-460f, 460f))
                        } else {
                            onZoomPan(1f, 0f, 0f)
                        }
                    }
                }
            }
            .pointerInput(activeTool, penColorValue, penWidthNorm, highlighterColorValue, highlighterWidthNorm, page.pageNumber) {
                if (activeTool == PdfTool.PEN || activeTool == PdfTool.HIGHLIGHTER) {
                    detectDragGestures(
                        onDragStart = { start ->
                            livePoints.clear()
                            livePoints.add(NormPoint((start.x / size.width).coerceIn(0f, 1f), (start.y / size.height).coerceIn(0f, 1f)))
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val pt = NormPoint((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f))
                            livePoints.add(pt)
                        },
                        onDragEnd = {
                            if (livePoints.size >= 2) {
                                val isHi = activeTool == PdfTool.HIGHLIGHTER
                                onAddStroke(
                                    InkStroke(
                                        id = "s_${UUID.randomUUID().toString().take(6)}",
                                        points = livePoints.toList(),
                                        colorValue = if (isHi) highlighterColorValue else penColorValue,
                                        strokeWidthNorm = if (isHi) highlighterWidthNorm else penWidthNorm,
                                        isHighlighter = isHi,
                                    ),
                                )
                            }
                            livePoints.clear()
                        },
                        onDragCancel = { livePoints.clear() },
                    )
                }
            },
    ) {
        val density = LocalDensity.current
        val pageWidthPx = with(density) { maxWidth.toPx() }
        val pageHeightPx = with(density) { maxHeight.toPx() }

        val bmp = realPageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "PDF page ${page.pageNumber}",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                page.lines.forEach { line ->
                    val ly = line.yNorm * h
                    val lh = line.heightNorm * h
                    val lx = line.xStartFrac * w
                    val lw = line.widthFrac * w

                    if (line.highlightColor != null && line.highlightWidthFrac > 0f) {
                        drawRoundRect(
                            color = line.highlightColor,
                            topLeft = Offset(line.highlightStartFrac * w, ly - lh * 0.35f + line.highlightOffsetY * h),
                            size = Size(line.highlightWidthFrac * w, lh * 1.9f),
                            cornerRadius = CornerRadius(lh * 0.7f, lh * 0.7f),
                        )
                    }
                    drawRoundRect(
                        color = if (line.isHeading) DocLineGray else DocLineLight,
                        topLeft = Offset(lx, ly),
                        size = Size(lw, lh),
                        cornerRadius = CornerRadius(lh / 2f, lh / 2f),
                    )
                }

                if (page.stickyNotes.any { it.hasArrowFromAbove }) {
                    val arrow = Path().apply {
                        moveTo(w * 0.89f, h * 0.33f)
                        quadraticTo(w * 0.96f, h * 0.42f, w * 0.88f, h * 0.495f)
                    }
                    drawPath(arrow, color = WarmTaupe.copy(alpha = 0.65f), style = Stroke(width = w * 0.0045f, cap = StrokeCap.Round))
                    drawLine(WarmTaupe.copy(alpha = 0.65f), Offset(w * 0.88f, h * 0.495f), Offset(w * 0.865f, h * 0.472f), strokeWidth = w * 0.0045f, cap = StrokeCap.Round)
                    drawLine(WarmTaupe.copy(alpha = 0.65f), Offset(w * 0.88f, h * 0.495f), Offset(w * 0.905f, h * 0.483f), strokeWidth = w * 0.0045f, cap = StrokeCap.Round)
                }

                if (page.hasSignature) {
                    val sig = Path().apply {
                        moveTo(w * 0.64f, h * 0.91f)
                        cubicTo(w * 0.68f, h * 0.86f, w * 0.72f, h * 0.93f, w * 0.75f, h * 0.885f)
                        cubicTo(w * 0.77f, h * 0.86f, w * 0.79f, h * 0.91f, w * 0.83f, h * 0.87f)
                        quadraticTo(w * 0.86f, h * 0.86f, w * 0.88f, h * 0.88f)
                    }
                    drawPath(sig, color = WarmTaupe.copy(alpha = 0.65f), style = Stroke(width = w * 0.004f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawLine(WarmTaupe.copy(alpha = 0.45f), Offset(w * 0.65f, h * 0.925f), Offset(w * 0.87f, h * 0.90f), strokeWidth = w * 0.003f, cap = StrokeCap.Round)
                }

                if (page.hasFoldedCorner) {
                    val fold = w * 0.14f
                    val cornerMask = Path().apply {
                        moveTo(w - fold, 0f)
                        lineTo(w, 0f)
                        lineTo(w, fold)
                        close()
                    }
                    drawPath(cornerMask, color = BlushCanvas)
                    val flap = Path().apply {
                        moveTo(w - fold, 0f)
                        lineTo(w - fold, fold * 0.88f)
                        quadraticTo(w - fold, fold, w - fold * 0.85f, fold)
                        lineTo(w, fold)
                        close()
                    }
                    drawPath(flap, color = Color(0xFFEBE4E2))
                }
            }
        }

        // Ink strokes + stamps overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val base = minOf(w, h)

            page.strokes.forEach { stroke ->
                if (stroke.points.size >= 2) {
                    val path = Path().apply {
                        moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
                        for (i in 1 until stroke.points.size) {
                            lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color(stroke.colorValue),
                        style = Stroke(width = stroke.strokeWidthNorm * base, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }

            if (livePoints.size >= 2) {
                val isHi = activeTool == PdfTool.HIGHLIGHTER
                val path = Path().apply {
                    moveTo(livePoints.first().x * w, livePoints.first().y * h)
                    for (i in 1 until livePoints.size) {
                        lineTo(livePoints[i].x * w, livePoints[i].y * h)
                    }
                }
                drawPath(
                    path = path,
                    color = Color(if (isHi) highlighterColorValue else penColorValue),
                    style = Stroke(width = (if (isHi) highlighterWidthNorm else penWidthNorm) * base, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            page.stamps.forEach { st ->
                val cx = st.x * w
                val cy = st.y * h
                val r = base * 0.046f
                val col = Color(st.colorValue)
                when (st.type) {
                    StampType.HEART -> {
                        val p = Path().apply {
                            moveTo(cx, cy + r * 0.8f)
                            cubicTo(cx - r * 1.1f, cy + r * 0.1f, cx - r * 1.0f, cy - r * 0.9f, cx, cy - r * 0.25f)
                            cubicTo(cx + r * 1.0f, cy - r * 0.9f, cx + r * 1.1f, cy + r * 0.1f, cx, cy + r * 0.8f)
                            close()
                        }
                        drawPath(p, col.copy(alpha = 0.85f))
                    }
                    StampType.STAR -> {
                        val p = Path()
                        for (i in 0 until 10) {
                            val rad = if (i % 2 == 0) r else r * 0.48f
                            val ang = (i * 36.0 - 90.0) * PI / 180.0
                            val px = cx + (cos(ang) * rad).toFloat()
                            val py = cy + (sin(ang) * rad).toFloat()
                            if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
                        }
                        p.close()
                        drawPath(p, col.copy(alpha = 0.9f))
                    }
                    StampType.CHECK -> {
                        val p = Path().apply {
                            moveTo(cx - r * 0.65f, cy)
                            lineTo(cx - r * 0.15f, cy + r * 0.55f)
                            lineTo(cx + r * 0.72f, cy - r * 0.55f)
                        }
                        drawPath(p, col, style = Stroke(width = r * 0.30f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    StampType.SPARKLE -> {
                        val p = Path().apply {
                            moveTo(cx, cy - r)
                            quadraticTo(cx, cy, cx + r, cy)
                            quadraticTo(cx, cy, cx, cy + r)
                            quadraticTo(cx, cy, cx - r, cy)
                            quadraticTo(cx, cy, cx, cy - r)
                            close()
                        }
                        drawPath(p, col.copy(alpha = 0.85f))
                    }
                }
            }
        }

        // Draggable Pastel Sticky Notes & Plain Text Annotations
        page.stickyNotes.forEach { note ->
            val noteWidth = 86.dp
            val noteWidthPx = with(density) { noteWidth.toPx() }
            val noteHeightPx = with(density) { 80.dp.toPx() }
            val offsetX = (note.x * pageWidthPx - noteWidthPx / 2f).roundToInt()
            val offsetY = (note.y * pageHeightPx - noteHeightPx / 2f).roundToInt()

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .rotate(note.rotationDeg)
                    .pointerInput(note.id) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val nx = note.x + drag.x / pageWidthPx
                            val ny = note.y + drag.y / pageHeightPx
                            onNoteMoved(note.id, nx, ny)
                        }
                    }
                    .clickable { onNoteClicked(note) },
            ) {
                Box(
                    modifier = Modifier
                        .width(noteWidth)
                        .then(
                            if (note.isPlainText) Modifier
                            else Modifier
                                .shadow(3.dp, RoundedCornerShape(4.dp), ambientColor = CocoaInk.copy(alpha = 0.14f))
                                .background(note.backgroundColor, RoundedCornerShape(4.dp)),
                        )
                        .padding(horizontal = 8.dp, vertical = if (note.isPlainText) 4.dp else 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = note.text,
                        fontFamily = CaveatFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (note.isPlainText) 15.sp else 12.5.sp,
                        lineHeight = if (note.isPlainText) 16.sp else 13.5.sp,
                        color = NoteInk,
                        textAlign = TextAlign.Center,
                    )
                }
                if (note.hasTape && !note.isPlainText) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-6).dp)
                            .size(width = 16.dp, height = 16.dp)
                            .rotate(-6f)
                            .background(TapeBeige, RoundedCornerShape(2.dp)),
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPageThumbnail(
    page: PdfPageData,
    pdfUriString: String?,
    pdfInternalPath: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val realThumb by produceState<Bitmap?>(
        initialValue = null,
        key1 = page.isRealPdfPage,
        key2 = page.realPdfPageIndex,
        key3 = pdfInternalPath ?: pdfUriString,
    ) {
        value = if (page.isRealPdfPage) {
            MediaExportHelper.renderPdfPageBitmap(
                context = context,
                uriString = pdfUriString,
                internalFilePath = pdfInternalPath,
                pageIndex = page.realPdfPageIndex,
                targetWidth = 140,
            )
        } else null
    }

    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 50.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(PureWhiteSurface)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) CocoaInk.copy(alpha = 0.62f) else HairlineWarm,
                shape = RoundedCornerShape(6.dp),
            )
            .clickable { onClick() }
            .testTag("pdf_thumb_${page.pageNumber}"),
    ) {
        val bmp = realThumb
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Page ${page.pageNumber}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                val w = size.width
                val h = size.height
                page.lines.take(8).forEach { line ->
                    val ly = line.yNorm * h
                    val col = line.highlightColor ?: DocLineLight
                    drawLine(
                        color = col.copy(alpha = if (line.highlightColor != null) 0.8f else 0.9f),
                        start = Offset(line.xStartFrac * w, ly),
                        end = Offset((line.xStartFrac + line.widthFrac).coerceAtMost(0.95f) * w, ly),
                        strokeWidth = if (line.highlightColor != null) 3.2f else 1.8f,
                        cap = StrokeCap.Round,
                    )
                }
                page.stickyNotes.forEach { n ->
                    drawRoundRect(
                        color = n.backgroundColor,
                        topLeft = Offset(n.x * w - 4f, n.y * h - 4f),
                        size = Size(8f, 8f),
                        cornerRadius = CornerRadius(1.5f, 1.5f),
                    )
                }
            }
        }
        if (page.isBookmarked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD8847F)),
            )
        }
    }
}
