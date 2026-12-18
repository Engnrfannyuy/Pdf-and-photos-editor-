package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.SentimentSatisfied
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.CanvasSticker
import com.example.model.CropRatio
import com.example.model.ImageEditorState
import com.example.model.InkStroke
import com.example.model.NormPoint
import com.example.model.PhotoFilter
import com.example.model.StickerKind
import com.example.model.StudioTool
import com.example.model.TextLayer
import com.example.model.toColorMatrixArray
import com.example.ui.components.FiltersTricolorIcon
import com.example.ui.components.StickerGraphic
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCanvas
import com.example.ui.theme.BlushPill
import com.example.ui.theme.BlushPillStrong
import com.example.ui.theme.CaveatFontFamily
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.HairlineWarm
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.QuicksandFontFamily
import com.example.ui.theme.SoftTaupe
import com.example.ui.theme.StickerLavender
import com.example.ui.theme.StickerMint
import com.example.ui.theme.StickerPink
import com.example.ui.theme.StickerYellow
import com.example.ui.theme.WarmTaupe
import java.util.UUID
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageStudioScreen(
    state: ImageEditorState,
    onToolSelected: (StudioTool) -> Unit,
    onFilterSelected: (PhotoFilter) -> Unit,
    onCropRatioSelected: (CropRatio) -> Unit,
    onRotate90: () -> Unit,
    onPickPhoto: () -> Unit,
    onAddSticker: (StickerKind, String?, Long) -> Unit,
    onSelectSticker: (String?) -> Unit,
    onTransformSticker: (String, Float, Float, Float, Float) -> Unit,
    onScaleSticker: (String, Float) -> Unit,
    onRemoveSticker: (String) -> Unit,
    onAddTextLayer: (String, Long, Boolean, Boolean) -> Unit,
    onSelectTextLayer: (String?) -> Unit,
    onTransformTextLayer: (String, Float, Float, Float, Float) -> Unit,
    onRemoveTextLayer: (String) -> Unit,
    onClearSelections: () -> Unit,
    onSetBrushColor: (Long) -> Unit,
    onSetBrushWidth: (Float) -> Unit,
    onAddDoodleStroke: (InkStroke) -> Unit,
    onClearDoodles: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onSave: () -> Unit,
    onMakePdfOpenInEditor: () -> Unit,
    onMakePdfSaveViaPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val liveStroke = remember { mutableStateListOf<NormPoint>() }
    var showTextSheet by remember { mutableStateOf(false) }
    var showMakePdfSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BlushCanvas),
    ) {
        // Top App Bar: "Image Studio" | Undo | Redo | Save pill
        Surface(
            color = CreamBackground,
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
                        .padding(start = 18.dp, end = 14.dp, top = 10.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.image_studio_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp),
                        color = CocoaInk,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onUndo,
                        enabled = state.undoStack.isNotEmpty(),
                        modifier = Modifier.testTag("studio_undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = stringResource(R.string.cd_undo),
                            tint = if (state.undoStack.isNotEmpty()) CocoaInk else SoftTaupe,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = state.redoStack.isNotEmpty(),
                        modifier = Modifier.testTag("studio_redo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Redo,
                            contentDescription = stringResource(R.string.cd_redo),
                            tint = if (state.redoStack.isNotEmpty()) CocoaInk else SoftTaupe,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(BlushPill)
                            .border(1.dp, BlushBorder, RoundedCornerShape(50))
                            .clickable(enabled = !state.isProcessing) { onSave() }
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                            .testTag("studio_save_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CocoaInk,
                        )
                    }
                }
                AnimatedVisibility(visible = state.isProcessing) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = BlushBorder,
                        trackColor = BlushCanvas,
                    )
                }
            }
        }

        // Main Soft Blush Workspace holding Photo Frame + Floating "Make PDF" button
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(BlushCanvas)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                contentAlignment = Alignment.Center,
            ) {
                val aspect = state.cropRatio.ratio ?: 1f
                val colorFilter = remember(state.filter) {
                    ColorFilter.colorMatrix(ColorMatrix(state.filter.toColorMatrixArray()))
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect.coerceIn(0.72f, 1.4f))
                        .shadow(8.dp, RoundedCornerShape(26.dp), ambientColor = CocoaInk.copy(alpha = 0.12f))
                        .clip(RoundedCornerShape(26.dp))
                        .background(PureWhiteSurface)
                        .pointerInput(state.activeTool) {
                            if (state.activeTool != StudioTool.DOODLE) {
                                detectTapGestures { onClearSelections() }
                            }
                        }
                        .pointerInput(state.activeTool, state.brushColorValue, state.brushWidthNorm) {
                            if (state.activeTool == StudioTool.DOODLE) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        liveStroke.clear()
                                        liveStroke.add(NormPoint((start.x / size.width).coerceIn(0f, 1f), (start.y / size.height).coerceIn(0f, 1f)))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        liveStroke.add(NormPoint((change.position.x / size.width).coerceIn(0f, 1f), (change.position.y / size.height).coerceIn(0f, 1f)))
                                    },
                                    onDragEnd = {
                                        if (liveStroke.size >= 2) {
                                            onAddDoodleStroke(
                                                InkStroke(
                                                    id = "d_${UUID.randomUUID().toString().take(6)}",
                                                    points = liveStroke.toList(),
                                                    colorValue = state.brushColorValue,
                                                    strokeWidthNorm = state.brushWidthNorm,
                                                ),
                                            )
                                        }
                                        liveStroke.clear()
                                    },
                                    onDragCancel = { liveStroke.clear() },
                                )
                            }
                        },
                ) {
                    val density = LocalDensity.current
                    val canvasW = with(density) { maxWidth.toPx() }
                    val canvasH = with(density) { maxHeight.toPx() }

                    StudioSourcePhoto(
                        drawableRes = state.sourceDrawableRes,
                        uriString = state.sourceUriString,
                        colorFilter = colorFilter,
                        rotationDegrees = state.rotationDegrees,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Saved & live Doodle Brush strokes
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val minD = minOf(w, h)
                        state.strokes.forEach { stroke ->
                            if (stroke.points.size >= 2) {
                                val path = Path().apply {
                                    moveTo(stroke.points.first().x * w, stroke.points.first().y * h)
                                    for (i in 1 until stroke.points.size) {
                                        lineTo(stroke.points[i].x * w, stroke.points[i].y * h)
                                    }
                                }
                                drawPath(
                                    path,
                                    color = Color(stroke.colorValue),
                                    style = Stroke(stroke.strokeWidthNorm * minD, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                        if (liveStroke.size >= 2) {
                            val path = Path().apply {
                                moveTo(liveStroke.first().x * w, liveStroke.first().y * h)
                                for (i in 1 until liveStroke.size) {
                                    lineTo(liveStroke[i].x * w, liveStroke[i].y * h)
                                }
                            }
                            drawPath(
                                path,
                                color = Color(state.brushColorValue),
                                style = Stroke(state.brushWidthNorm * minD, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                    }

                    // Draggable + Pinch-to-Zoom + Rotatable StickerLayer items
                    state.stickers.forEach { sticker ->
                        val isSelected = sticker.id == state.selectedStickerId
                        val halfBoxPx = with(density) { 42.dp.toPx() }
                        val ox = (sticker.x * canvasW - halfBoxPx).roundToInt()
                        val oy = (sticker.y * canvasH - halfBoxPx).roundToInt()

                        StickerGraphic(
                            sticker = sticker,
                            isSelected = isSelected,
                            modifier = Modifier
                                .offset { IntOffset(ox, oy) }
                                .pointerInput(sticker.id, state.activeTool) {
                                    if (state.activeTool != StudioTool.DOODLE) {
                                        detectTransformGestures { _, pan, zoom, rotation ->
                                            onSelectSticker(sticker.id)
                                            onTransformSticker(
                                                sticker.id,
                                                pan.x / canvasW,
                                                pan.y / canvasH,
                                                zoom,
                                                rotation,
                                            )
                                        }
                                    }
                                }
                                .clickable(enabled = state.activeTool != StudioTool.DOODLE) {
                                    onSelectSticker(if (isSelected) null else sticker.id)
                                },
                        )
                    }

                    // Dedicated Draggable + Pinch-to-Zoom + Rotatable TextLayer items
                    state.textLayers.forEach { layer ->
                        val isSelected = layer.id == state.selectedTextLayerId
                        val halfBoxPx = with(density) { 52.dp.toPx() }
                        val ox = (layer.x * canvasW - halfBoxPx).roundToInt()
                        val oy = (layer.y * canvasH - with(density) { 22.dp.toPx() }).roundToInt()

                        StyledTextLayerView(
                            layer = layer,
                            isSelected = isSelected,
                            modifier = Modifier
                                .offset { IntOffset(ox, oy) }
                                .pointerInput(layer.id, state.activeTool) {
                                    if (state.activeTool != StudioTool.DOODLE) {
                                        detectTransformGestures { _, pan, zoom, rotation ->
                                            onSelectTextLayer(layer.id)
                                            onTransformTextLayer(
                                                layer.id,
                                                pan.x / canvasW,
                                                pan.y / canvasH,
                                                zoom,
                                                rotation,
                                            )
                                        }
                                    }
                                }
                                .clickable(enabled = state.activeTool != StudioTool.DOODLE) {
                                    onSelectTextLayer(if (isSelected) null else layer.id)
                                },
                        )
                    }

                    // Compact selected layer control pill
                    val selSticker = state.stickers.firstOrNull { it.id == state.selectedStickerId }
                    val selText = state.textLayers.firstOrNull { it.id == state.selectedTextLayerId }
                    androidx.compose.animation.AnimatedVisibility(
                        visible = selSticker != null || selText != null,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PureWhiteSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, BlushBorder),
                            shadowElevation = 3.dp,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        selSticker?.let { onScaleSticker(it.id, -0.14f) }
                                        selText?.let { onTransformTextLayer(it.id, 0f, 0f, 0.88f, 0f) }
                                    },
                                ) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Smaller", tint = CocoaInk, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        selSticker?.let { onScaleSticker(it.id, 0.14f) }
                                        selText?.let { onTransformTextLayer(it.id, 0f, 0f, 1.14f, 0f) }
                                    },
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Larger", tint = CocoaInk, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        selSticker?.let { onRemoveSticker(it.id) }
                                        selText?.let { onRemoveTextLayer(it.id) }
                                    },
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = CocoaInk, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Right-aligned Blush "Make PDF" Pill Button (exact match to Screen 3!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = BlushPillStrong,
                    border = BorderStroke(1.dp, BlushBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !state.isProcessing) { showMakePdfSheet = true }
                        .testTag("studio_make_pdf_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = CocoaInk,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_make_pdf),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CocoaInk,
                        )
                    }
                }
            }
        }

        // Bottom Tools & Sub-Tool White Panel
        Surface(
            color = PureWhiteSurface,
            shadowElevation = 4.dp,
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
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StudioToolTab(
                        label = stringResource(R.string.tool_crop),
                        selected = state.activeTool == StudioTool.CROP,
                        onClick = { onToolSelected(StudioTool.CROP) },
                        testTag = "studio_tool_crop",
                    ) {
                        Icon(Icons.Outlined.Crop, contentDescription = null, tint = CocoaInk, modifier = Modifier.size(21.dp))
                    }
                    StudioToolTab(
                        label = stringResource(R.string.tool_filters),
                        selected = state.activeTool == StudioTool.FILTERS,
                        onClick = { onToolSelected(StudioTool.FILTERS) },
                        testTag = "studio_tool_filters",
                    ) {
                        FiltersTricolorIcon(sizeDp = 22.dp)
                    }
                    StudioToolTab(
                        label = stringResource(R.string.tool_stickers),
                        selected = state.activeTool == StudioTool.STICKERS,
                        onClick = { onToolSelected(StudioTool.STICKERS) },
                        testTag = "studio_tool_stickers",
                    ) {
                        Icon(Icons.Outlined.SentimentSatisfied, contentDescription = null, tint = CocoaInk, modifier = Modifier.size(21.dp))
                    }
                    StudioToolTab(
                        label = stringResource(R.string.tool_text),
                        selected = state.activeTool == StudioTool.TEXT,
                        onClick = {
                            onToolSelected(StudioTool.TEXT)
                            showTextSheet = true
                        },
                        testTag = "studio_tool_text",
                    ) {
                        Text(
                            text = "T",
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Medium,
                            fontSize = 21.sp,
                            color = CocoaInk,
                        )
                    }
                    StudioToolTab(
                        label = stringResource(R.string.tool_doodle_brush),
                        selected = state.activeTool == StudioTool.DOODLE,
                        onClick = { onToolSelected(StudioTool.DOODLE) },
                        testTag = "studio_tool_doodle",
                    ) {
                        Icon(Icons.Outlined.Brush, contentDescription = null, tint = CocoaInk, modifier = Modifier.size(21.dp))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HairlineWarm.copy(alpha = 0.7f)),
                )

                when (state.activeTool) {
                    StudioTool.FILTERS -> FilterPreviewTray(
                        drawableRes = state.sourceDrawableRes,
                        uriString = state.sourceUriString,
                        selectedFilter = state.filter,
                        onFilterSelected = onFilterSelected,
                    )
                    StudioTool.CROP -> CropSubTray(
                        selectedRatio = state.cropRatio,
                        onRatioSelected = onCropRatioSelected,
                        onRotate = onRotate90,
                        onChangePhoto = onPickPhoto,
                    )
                    StudioTool.STICKERS -> StickerSubTray(
                        onAddSticker = { kind, txt -> onAddSticker(kind, txt, 0xFFE996A5) },
                    )
                    StudioTool.TEXT -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(98.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Button(
                            onClick = { showTextSheet = true },
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text("Add Custom Text Layer", fontWeight = FontWeight.Bold)
                        }
                    }
                    StudioTool.DOODLE -> DoodleSubTray(
                        brushColorValue = state.brushColorValue,
                        brushWidthNorm = state.brushWidthNorm,
                        onSelectColor = onSetBrushColor,
                        onSelectWidth = onSetBrushWidth,
                        onClear = onClearDoodles,
                    )
                }
            }
        }
    }

    // Styled TextLayer Modal Bottom Sheet
    if (showTextSheet) {
        var draft by remember { mutableStateOf("") }
        var colorHex by remember { mutableStateOf(0xFFE996A5L) }
        var pillBg by remember { mutableStateOf(true) }
        var handwritten by remember { mutableStateOf(false) }

        ModalBottomSheet(
            onDismissRequest = { showTextSheet = false },
            containerColor = CreamBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text("Add Text Layer", style = MaterialTheme.typography.titleMedium, color = CocoaInk)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Type a sweet caption...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("Sweet Day", "Cozy Vibes", "Morning Latte", "Besties")) { phrase ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(BlushCanvas)
                                .border(1.dp, HairlineWarm, RoundedCornerShape(50))
                                .clickable { draft = phrase }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) { Text(phrase, style = MaterialTheme.typography.labelMedium, color = CocoaInk) }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = pillBg,
                        onClick = { pillBg = true },
                        label = { Text("Pill Card") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlushPill),
                    )
                    FilterChip(
                        selected = !pillBg,
                        onClick = { pillBg = false },
                        label = { Text("White Outline") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlushPill),
                    )
                    FilterChip(
                        selected = handwritten,
                        onClick = { handwritten = !handwritten },
                        label = { Text("Script") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BlushPill),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        0xFFE996A5L to Color(0xFFE996A5),
                        0xFF3E3331L to CocoaInk,
                        0xFF9AC9B8L to Color(0xFF9AC9B8),
                        0xFFB8A2E6L to Color(0xFFB8A2E6),
                        0xFFE9B96CL to Color(0xFFE9B96C),
                    ).forEach { (hex, col) ->
                        val sel = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (sel) 26.dp else 20.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) CocoaInk else HairlineWarm, CircleShape),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        onAddTextLayer(draft.trim().ifBlank { "Sweet Day" }, colorHex, pillBg, handwritten)
                        showTextSheet = false
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                ) {
                    Text("Place on Photo", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }

    // "Make PDF" Dual Bridge Sheet (CreateDocument OR Open directly in PDF Editor!)
    if (showMakePdfSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMakePdfSheet = false },
            containerColor = CreamBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp)) {
                Text("Make PDF from Photo", style = MaterialTheme.typography.titleMedium, color = CocoaInk)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Flattens your filter, crop, stickers, text layers & doodles onto an A4 pastel PDF page.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmTaupe,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = {
                        showMakePdfSheet = false
                        onMakePdfOpenInEditor()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("make_pdf_open_editor"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open in PDF Editor", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        showMakePdfSheet = false
                        onMakePdfSaveViaPicker()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("make_pdf_create_doc"),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, BlushBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                ) {
                    Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save PDF As… (File Picker)", fontWeight = FontWeight.SemiBold)
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun StyledTextLayerView(
    layer: TextLayer,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val fontFamily = if (layer.isHandwritten) CaveatFontFamily else QuicksandFontFamily
    val fontSize = ((if (layer.isHandwritten) 24f else 18f) * layer.scale).sp
    Box(
        modifier = modifier
            .rotate(layer.rotationDeg)
            .then(
                if (isSelected) Modifier
                    .border(1.5.dp, CocoaInk.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(3.dp)
                else Modifier,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (layer.hasPillBackground) {
            Box(
                modifier = Modifier
                    .shadow(2.dp, RoundedCornerShape(16.dp))
                    .background(PureWhiteSurface, RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = layer.text,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = Color(layer.colorValue),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            Box(contentAlignment = Alignment.Center) {
                listOf(Offset(-1.6f, 0f), Offset(1.6f, 0f), Offset(0f, -1.6f), Offset(0f, 1.6f)).forEach { off ->
                    Text(
                        text = layer.text,
                        modifier = Modifier.offset(x = off.x.dp, y = off.y.dp),
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSize,
                        color = PureWhiteSurface,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = layer.text,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = Color(layer.colorValue),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StudioSourcePhoto(
    drawableRes: Int?,
    uriString: String?,
    colorFilter: ColorFilter?,
    rotationDegrees: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val rotatedMod = if (rotationDegrees % 360f != 0f) modifier.rotate(rotationDegrees) else modifier
    when {
        !uriString.isNullOrBlank() -> AsyncImage(
            model = ImageRequest.Builder(context)
                .data(Uri.parse(uriString))
                .crossfade(true)
                .build(),
            contentDescription = "Studio photo",
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = rotatedMod,
        )
        drawableRes != null -> Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "Studio photo",
            contentScale = ContentScale.Crop,
            colorFilter = colorFilter,
            modifier = rotatedMod,
        )
        else -> Box(modifier = modifier.background(BlushCanvas))
    }
}

@Composable
private fun StudioToolTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (selected) BlushPill else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            icon()
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) CocoaInk else WarmTaupe,
            maxLines = 1,
        )
    }
}

@Composable
private fun FilterPreviewTray(
    drawableRes: Int?,
    uriString: String?,
    selectedFilter: PhotoFilter,
    onFilterSelected: (PhotoFilter) -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(PhotoFilter.entries) { filter ->
            val isSelected = filter == selectedFilter
            val cf = remember(filter) {
                ColorFilter.colorMatrix(ColorMatrix(filter.toColorMatrixArray()))
            }
            Column(
                modifier = Modifier
                    .width(74.dp)
                    .clickable { onFilterSelected(filter) }
                    .testTag("studio_filter_${filter.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) BlushBorder else HairlineWarm,
                            shape = RoundedCornerShape(12.dp),
                        ),
                ) {
                    StudioSourcePhoto(
                        drawableRes = drawableRes,
                        uriString = uriString,
                        colorFilter = cf,
                        rotationDegrees = 0f,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    ),
                    color = CocoaInk,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CropSubTray(
    selectedRatio: CropRatio,
    onRatioSelected: (CropRatio) -> Unit,
    onRotate: () -> Unit,
    onChangePhoto: () -> Unit,
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(CropRatio.entries) { ratio ->
            val sel = ratio == selectedRatio
            Box(
                modifier = Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (sel) BlushPill else CreamBackground)
                    .border(1.dp, if (sel) BlushBorder else HairlineWarm, RoundedCornerShape(50))
                    .clickable { onRatioSelected(ratio) }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    ratio.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = CocoaInk,
                )
            }
        }
        item {
            OutlinedButton(
                onClick = onRotate,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, BlushBorder),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                modifier = Modifier.height(44.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Rotate")
            }
        }
        item {
            Button(
                onClick = onChangePhoto,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = BlushPillStrong, contentColor = CocoaInk),
                modifier = Modifier.height(44.dp),
            ) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Photo")
            }
        }
    }
}

@Composable
private fun StickerSubTray(
    onAddSticker: (StickerKind, String?) -> Unit,
) {
    val trayItems = listOf(
        StickerKind.SMILE_STAR to null,
        StickerKind.SWEET_DAY to "Sweet\nDay",
        StickerKind.DAISY to null,
        StickerKind.HEART_PINK to null,
        StickerKind.HEART_MINT to null,
        StickerKind.SQUIGGLE to null,
        StickerKind.SPARKLE to null,
        StickerKind.RIBBON to null,
        StickerKind.CLOUD to null,
    )
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(trayItems) { (kind, label) ->
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BlushCanvas)
                    .border(1.dp, HairlineWarm, RoundedCornerShape(16.dp))
                    .clickable { onAddSticker(kind, label) },
                contentAlignment = Alignment.Center,
            ) {
                StickerGraphic(
                    sticker = CanvasSticker(
                        id = "prev_${kind.name}",
                        kind = kind,
                        x = 0.5f,
                        y = 0.5f,
                        scale = 0.65f,
                        customText = label,
                    ),
                    isSelected = false,
                    baseSize = 54.dp,
                )
            }
        }
    }
}

@Composable
private fun DoodleSubTray(
    brushColorValue: Long,
    brushWidthNorm: Float,
    onSelectColor: (Long) -> Unit,
    onSelectWidth: (Float) -> Unit,
    onClear: () -> Unit,
) {
    val swatches = listOf(
        0xFFFFFFFF to PureWhiteSurface,
        0xFFF8B7C1 to StickerPink,
        0xFFFCE489 to StickerYellow,
        0xFFCDE9DF to StickerMint,
        0xFFD5C8F5 to StickerLavender,
        0xFF3E3331 to CocoaInk,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(98.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            swatches.forEach { (hex, col) ->
                val sel = brushColorValue == hex
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onSelectColor(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (sel) 26.dp else 20.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(if (sel) 2.5.dp else 1.dp, if (sel) CocoaInk else HairlineWarm, CircleShape),
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(0.008f to 6.dp, 0.014f to 10.dp, 0.024f to 15.dp).forEach { (wNorm, dotDp) ->
                val sel = brushWidthNorm == wNorm
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (sel) BlushPill else Color.Transparent)
                        .clickable { onSelectWidth(wNorm) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(dotDp)
                            .clip(CircleShape)
                            .background(CocoaInk),
                    )
                }
            }
            IconButton(onClick = onClear) {
                Icon(Icons.Outlined.Close, contentDescription = "Clear doodles", tint = WarmTaupe, modifier = Modifier.size(18.dp))
            }
        }
    }
}
