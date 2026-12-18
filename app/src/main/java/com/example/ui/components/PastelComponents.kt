package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.StudioTab
import com.example.ui.theme.BlushBorder
import com.example.ui.theme.BlushPill
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.HairlineWarm
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.StickerCoral
import com.example.ui.theme.StickerLavender
import com.example.ui.theme.StickerPeach
import com.example.ui.theme.StickerPink
import com.example.ui.theme.WarmTaupe

/**
 * Clean circular chat-status glyph matching the Status Saver header style.
 */
@Composable
fun StatusSaverGlyph(
    modifier: Modifier = Modifier,
    color: Color = CocoaInk,
) {
    Canvas(modifier = modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(w * 0.12f, h * 0.10f, w * 0.90f, h * 0.86f))
        }
        drawPath(path, color = color, style = stroke)
        // Small speech tail bottom-left
        val tail = Path().apply {
            moveTo(w * 0.24f, h * 0.72f)
            lineTo(w * 0.13f, h * 0.91f)
            lineTo(w * 0.36f, h * 0.81f)
        }
        drawPath(tail, color = PureWhiteSurface)
        drawPath(tail, color = color, style = stroke)
        // Inner minimal status ring arc
        drawArc(
            color = color,
            startAngle = -55f,
            sweepAngle = 210f,
            useCenter = false,
            topLeft = Offset(w * 0.33f, h * 0.30f),
            size = Size(w * 0.36f, h * 0.36f),
            style = Stroke(width = w * 0.075f, cap = StrokeCap.Round),
        )
        drawCircle(
            color = color,
            radius = w * 0.05f,
            center = Offset(w * 0.65f, h * 0.33f),
        )
    }
}

/**
 * Overlapping tricolor pastel circles matching the Image Studio "Filters" tool icon.
 */
@Composable
fun FiltersTricolorIcon(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 24.dp,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val r = w * 0.28f
        drawCircle(color = StickerCoral.copy(alpha = 0.88f), radius = r, center = Offset(w * 0.50f, w * 0.33f))
        drawCircle(color = StickerPeach.copy(alpha = 0.85f), radius = r, center = Offset(w * 0.33f, w * 0.63f))
        drawCircle(color = StickerLavender.copy(alpha = 0.88f), radius = r, center = Offset(w * 0.67f, w * 0.63f))
        drawCircle(color = Color.White.copy(alpha = 0.6f), radius = w * 0.11f, center = Offset(w * 0.50f, w * 0.52f))
    }
}

/**
 * Minimalist rubber stamp icon matching the PDF Editor floating toolbar.
 */
@Composable
fun RubberStampIcon(
    modifier: Modifier = Modifier,
    tint: Color = CocoaInk,
) {
    Canvas(modifier = modifier.size(21.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Top knob
        drawCircle(
            color = tint,
            radius = w * 0.15f,
            center = Offset(w * 0.50f, h * 0.22f),
            style = stroke,
        )
        // Neck & stem
        val body = Path().apply {
            moveTo(w * 0.42f, h * 0.35f)
            lineTo(w * 0.39f, h * 0.54f)
            lineTo(w * 0.20f, h * 0.62f)
            lineTo(w * 0.20f, h * 0.74f)
            lineTo(w * 0.80f, h * 0.74f)
            lineTo(w * 0.80f, h * 0.62f)
            lineTo(w * 0.61f, h * 0.54f)
            lineTo(w * 0.58f, h * 0.35f)
        }
        drawPath(body, color = tint, style = stroke)
        // Stamp base line
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.18f, h * 0.84f),
            size = Size(w * 0.64f, h * 0.06f),
            cornerRadius = CornerRadius(4f, 4f),
        )
    }
}

/**
 * Ultra-clean compact bottom navigation bar matching Pastel Studio aesthetic
 * while respecting WindowInsets.navigationBars and 48dp minimum touch targets.
 */
@Composable
fun PastelBottomNavBar(
    currentTab: StudioTab,
    onTabSelected: (StudioTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = PureWhiteSurface,
        shadowElevation = 4.dp,
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(HairlineWarm),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudioTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val icon = when (tab) {
                        StudioTab.STATUSES -> if (selected) Icons.Filled.GridView else Icons.Outlined.GridView
                        StudioTab.PDF -> if (selected) Icons.Filled.Description else Icons.Outlined.Description
                        StudioTab.STUDIO -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                    }
                    val pillColor = if (selected) BlushPill else Color.Transparent
                    val borderColor = if (selected) BlushBorder.copy(alpha = 0.7f) else Color.Transparent
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .padding(horizontal = 4.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(pillColor)
                            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
                            .clickable(role = Role.Tab) { onTabSelected(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (selected) CocoaInk else WarmTaupe,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (tab) {
                                    StudioTab.STATUSES -> "Statuses"
                                    StudioTab.PDF -> "PDF"
                                    StudioTab.STUDIO -> "Studio"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.5.sp,
                                ),
                                color = if (selected) CocoaInk else WarmTaupe,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tiny pastel dot color preview used across PDF & Doodle brush toolbars.
 */
@Composable
fun PastelColorSwatchDot(
    color: Color,
    isSelected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(if (isSelected) 28.dp else 22.dp)
                .clip(RoundedCornerShape(50))
                .background(color)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) CocoaInk else HairlineWarm,
                    shape = RoundedCornerShape(50),
                ),
        )
    }
}
