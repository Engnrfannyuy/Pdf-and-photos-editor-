package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.example.R
import com.example.model.MediaKind
import com.example.model.StatusFilter
import com.example.model.StatusFolderGrant
import com.example.model.StatusItem
import com.example.ui.components.StatusSaverGlyph
import com.example.ui.theme.BadgeScrim
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushCanvas
import com.example.ui.theme.BlushFab
import com.example.ui.theme.BlushPill
import com.example.ui.theme.BlushPillStrong
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.HairlineWarm
import com.example.ui.theme.HeartRose
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SearchOutline
import com.example.ui.theme.WarmTaupe

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusSaverScreen(
    statuses: List<StatusItem>,
    grantedFolders: List<StatusFolderGrant>,
    isLoading: Boolean,
    selectedFilter: StatusFilter,
    searchQuery: String,
    previewStatusIndex: Int?,
    onFilterChange: (StatusFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleSave: (StatusItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenPreviewAtIndex: (Int?) -> Unit,
    onSaveAll: () -> Unit,
    onGrantStatusFolder: () -> Unit,
    onRemoveStatusFolder: (String) -> Unit,
    onRescanFolders: () -> Unit,
    onImportFromDevice: () -> Unit,
    onShareStatus: (StatusItem) -> Unit,
    onEditInStudio: (StatusItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFabSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val mediaImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(VideoFrameDecoder.Factory()) }
            .crossfade(true)
            .build()
    }

    val filteredStatuses = remember(statuses, selectedFilter, searchQuery) {
        statuses.filter { item ->
            val filterMatch = when (selectedFilter) {
                StatusFilter.ALL -> true
                StatusFilter.PHOTOS -> item.kind == MediaKind.PHOTO
                StatusFilter.VIDEOS -> item.kind == MediaKind.VIDEO
                StatusFilter.SAVED -> item.isSaved
            }
            val queryMatch = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.subtitle.contains(searchQuery, ignoreCase = true)
            filterMatch && queryMatch
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CreamBackground),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter),
        ) {
            // Header Row: circular status glyph + "Status Saver" title + subtle SAF Folder button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusSaverGlyph(color = CocoaInk)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.status_saver_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 23.sp),
                    color = CocoaInk,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = { showFabSheet = true },
                    modifier = Modifier.testTag("grant_folder_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = "Manage Statuses folder access",
                        tint = if (grantedFolders.isNotEmpty()) CocoaInk else WarmTaupe,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Filter Pills: All | Photos | Videos | Saved
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(StatusFilter.entries) { filter ->
                    val isSelected = filter == selectedFilter
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) BlushPill else PureWhiteSurface,
                        animationSpec = spring(),
                        label = "chip_bg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) BlushBorder else HairlineWarm,
                        animationSpec = spring(),
                        label = "chip_border",
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .clip(RoundedCornerShape(50))
                            .background(bgColor)
                            .border(1.dp, borderColor, RoundedCornerShape(50))
                            .clickable { onFilterChange(filter) }
                            .padding(horizontal = 18.dp)
                            .testTag("status_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.5.sp,
                            ),
                            color = CocoaInk,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Rounded Pill Search Bar
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(44.dp),
                shape = RoundedCornerShape(24.dp),
                color = PureWhiteSurface,
                border = BorderStroke(1.dp, SearchOutline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = WarmTaupe,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = WarmTaupe.copy(alpha = 0.85f),
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = CocoaInk),
                            cursorBrush = SolidColor(CocoaInk),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("status_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = WarmTaupe,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = BlushBorder,
                    trackColor = BlushCanvas,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredStatuses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(BlushCanvas),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selectedFilter == StatusFilter.SAVED) {
                                    Icons.Outlined.Download
                                } else Icons.Outlined.Search,
                                contentDescription = null,
                                tint = WarmTaupe,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (selectedFilter == StatusFilter.SAVED) {
                                "No saved statuses yet"
                            } else "No matching statuses",
                            style = MaterialTheme.typography.titleMedium,
                            color = CocoaInk,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (selectedFilter == StatusFilter.SAVED) {
                                "Tap Save on any card to copy it to your gallery."
                            } else "Try another keyword or grant access to your .Statuses folder.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmTaupe,
                        )
                    }
                }
            } else {
                // 2-Column Rounded Status Grid (exact match to Screen 1!)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 2.dp,
                        bottom = 84.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(filteredStatuses, key = { _, item -> item.id }) { idx, item ->
                        StatusMediaCard(
                            item = item,
                            imageLoader = mediaImageLoader,
                            onCardClick = { onOpenPreviewAtIndex(idx) },
                            onSaveClick = { onToggleSave(item) },
                            onFavoriteClick = { onToggleFavorite(item.id) },
                        )
                    }
                }
            }
        }

        // Centered Circular Blush Floating Download Button (exact match to Screen 1!)
        FloatingActionButton(
            onClick = { showFabSheet = true },
            shape = CircleShape,
            containerColor = BlushFab,
            contentColor = CocoaInk,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .size(56.dp)
                .border(1.dp, BlushBorder, CircleShape)
                .testTag("status_fab_save_all"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = stringResource(R.string.cd_save_all),
                modifier = Modifier.size(26.dp),
            )
        }
    }

    // SAF Folder Access + Save All / Import Bottom Sheet
    if (showFabSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFabSheet = false },
            containerColor = CreamBackground,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "Status Saver & Folder Access",
                    style = MaterialTheme.typography.titleMedium,
                    color = CocoaInk,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Grant read access to WhatsApp or WhatsApp Business .Statuses folder using Scoped Storage (Android/media/.../Media/.Statuses).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WarmTaupe,
                )
                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        showFabSheet = false
                        onGrantStatusFolder()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_grant_statuses_folder"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BlushPillStrong,
                        contentColor = CocoaInk,
                    ),
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Grant .Statuses Folder Access", fontWeight = FontWeight.Bold)
                }

                if (grantedFolders.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Linked Folders", style = MaterialTheme.typography.labelLarge, color = WarmTaupe)
                        Text(
                            text = "Rescan",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = CocoaInk,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    onRescanFolders()
                                    showFabSheet = false
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    grantedFolders.forEach { grant ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(PureWhiteSurface)
                                .border(1.dp, HairlineWarm, RoundedCornerShape(14.dp))
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = CocoaInk, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = grant.displayLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CocoaInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onRemoveStatusFolder(grant.uriString) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove folder", tint = WarmTaupe, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        showFabSheet = false
                        onSaveAll()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_save_all_button"),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, BlushBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                ) {
                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save All to Gallery", fontWeight = FontWeight.SemiBold)
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        showFabSheet = false
                        onImportFromDevice()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_import_media_button"),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, HairlineWarm),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import via Photo Picker")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Full-Screen Swipeable Preview Dialog (Media3 ExoPlayer for videos, Coil for photos!)
    if (previewStatusIndex != null && filteredStatuses.isNotEmpty()) {
        val safeStart = previewStatusIndex.coerceIn(0, filteredStatuses.lastIndex)
        FullScreenStatusPagerDialog(
            items = filteredStatuses,
            initialIndex = safeStart,
            imageLoader = mediaImageLoader,
            onDismiss = { onOpenPreviewAtIndex(null) },
            onSave = onToggleSave,
            onFavorite = onToggleFavorite,
            onShare = onShareStatus,
            onEditInStudio = onEditInStudio,
        )
    }
}

@Composable
private fun StatusMediaCard(
    item: StatusItem,
    imageLoader: ImageLoader,
    onCardClick: () -> Unit,
    onSaveClick: () -> Unit,
    onFavoriteClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.86f)
            .clip(RoundedCornerShape(20.dp))
            .background(BlushCanvas)
            .border(1.dp, HairlineWarm.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .clickable { onCardClick() }
            .testTag("status_card_${item.id}"),
    ) {
        StatusCoilMedia(
            item = item,
            imageLoader = imageLoader,
            modifier = Modifier.fillMaxSize(),
        )

        if (item.showPlayBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(9.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(BadgeScrim),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_video),
                    tint = PureWhiteSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clickable { onFavoriteClick() }
                .testTag("status_fav_${item.id}"),
            contentAlignment = Alignment.TopEnd,
        ) {
            Box(
                modifier = Modifier
                    .padding(9.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(BadgeScrim.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = stringResource(R.string.cd_favorite),
                    tint = if (item.isFavorite) HeartRose else PureWhiteSurface,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .minimumInteractiveComponentSize()
                .clickable { onSaveClick() }
                .padding(8.dp)
                .clip(RoundedCornerShape(50))
                .background(if (item.isSaved) BlushPill else PureWhiteSurface.copy(alpha = 0.94f))
                .border(
                    width = 1.dp,
                    color = if (item.isSaved) BlushBorder else Color.White,
                    shape = RoundedCornerShape(50),
                )
                .padding(horizontal = 11.dp, vertical = 5.dp)
                .testTag("status_save_${item.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (item.isSaved) Icons.Outlined.Check else Icons.Outlined.Download,
                    contentDescription = null,
                    tint = CocoaInk,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(if (item.isSaved) R.string.action_saved else R.string.action_save),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                    ),
                    color = CocoaInk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StatusCoilMedia(
    item: StatusItem,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    if (item.drawableRes != null) {
        Image(
            painter = painterResource(id = item.drawableRes),
            contentDescription = item.title,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else if (!item.uriString.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(Uri.parse(item.uriString))
                .crossfade(true)
                .build(),
            imageLoader = imageLoader,
            contentDescription = item.title,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(modifier = modifier.background(BlushCanvas))
    }
}

@Composable
private fun FullScreenStatusPagerDialog(
    items: List<StatusItem>,
    initialIndex: Int,
    imageLoader: ImageLoader,
    onDismiss: () -> Unit,
    onSave: (StatusItem) -> Unit,
    onFavorite: (String) -> Unit,
    onShare: (StatusItem) -> Unit,
    onEditInStudio: (StatusItem) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { items.size })
    val activeItem = items.getOrNull(pagerState.currentPage) ?: items.first()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(28.dp),
            color = CreamBackground,
            shadowElevation = 10.dp,
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeItem.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = CocoaInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${pagerState.currentPage + 1} of ${items.size} • ${activeItem.subtitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmTaupe,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onFavorite(activeItem.id) }) {
                        Icon(
                            imageVector = if (activeItem.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.cd_favorite),
                            tint = if (activeItem.isFavorite) HeartRose else WarmTaupe,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = CocoaInk,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.86f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(BlushCanvas),
                ) { pageIdx ->
                    val pageItem = items[pageIdx]
                    val isRealVideo = pageItem.kind == MediaKind.VIDEO &&
                        pageItem.mimeType.startsWith("video/") &&
                        !pageItem.uriString.isNullOrBlank() &&
                        pageIdx == pagerState.currentPage

                    if (isRealVideo) {
                        ExoPlayerVideoPreview(
                            uriString = pageItem.uriString,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        StatusCoilMedia(
                            item = pageItem,
                            imageLoader = imageLoader,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onSave(activeItem) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BlushPillStrong,
                            contentColor = CocoaInk,
                        ),
                    ) {
                        Icon(
                            if (activeItem.isSaved) Icons.Outlined.Check else Icons.Outlined.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (activeItem.isSaved) "Saved" else "Save", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onEditInStudio(activeItem) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(1.dp, BlushBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CocoaInk),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit", fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(
                        onClick = { onShare(activeItem) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PureWhiteSurface)
                            .border(1.dp, HairlineWarm, CircleShape),
                    ) {
                        Icon(
                            Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share),
                            tint = CocoaInk,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ExoPlayerVideoPreview(
    uriString: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val exoPlayer = remember(uriString) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(Uri.parse(uriString)))
            repeatMode = Player.REPEAT_MODE_ALL
            playWhenReady = true
            prepare()
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                player = exoPlayer
                useController = true
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        update = { view -> view.player = exoPlayer },
        modifier = modifier.background(Color.Black),
    )
}
