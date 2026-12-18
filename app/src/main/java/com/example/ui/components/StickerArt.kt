package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CanvasSticker
import com.example.model.StickerKind
import com.example.ui.theme.CocoaInk
import com.example.ui.theme.HeartRose
import com.example.ui.theme.NoteInk
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.QuicksandFontFamily
import com.example.ui.theme.StickerLavender
import com.example.ui.theme.StickerMint
import com.example.ui.theme.StickerPink
import com.example.ui.theme.StickerYellow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StickerGraphic(
    sticker: CanvasSticker,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    baseSize: Dp = 74.dp,
) {
    val boxModifier = modifier
        .rotate(sticker.rotationDeg)
        .then(
            if (isSelected) {
                Modifier
                    .border(1.5.dp, CocoaInk.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                    .padding(4.dp)
            } else Modifier,
        )

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        val scaledSize = baseSize * sticker.scale
        when (sticker.kind) {
            StickerKind.SMILE_STAR -> SmilingStarSticker(size = scaledSize)
            StickerKind.SWEET_DAY -> SweetDaySticker(text = sticker.customText ?: "Sweet\nDay", scale = sticker.scale)
            StickerKind.DAISY -> DaisySticker(size = scaledSize * 0.88f)
            StickerKind.HEART_PINK -> HeartSticker(fillColor = StickerPink, size = scaledSize * 0.62f)
            StickerKind.HEART_MINT -> HeartSticker(fillColor = StickerMint, size = scaledSize * 0.66f)
            StickerKind.SQUIGGLE -> SquiggleSticker(size = scaledSize * 1.18f)
            StickerKind.SPARKLE -> SparkleSticker(size = scaledSize * 0.72f)
            StickerKind.RIBBON -> RibbonSticker(size = scaledSize * 0.80f)
            StickerKind.CLOUD -> CloudSticker(size = scaledSize * 0.86f)
            StickerKind.TEXT_LABEL -> BubbleTextSticker(
                text = sticker.customText ?: "Cozy!",
                textColor = Color(sticker.colorValue),
                scale = sticker.scale,
            )
        }
    }
}

@Composable
fun SmilingStarSticker(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.46f
        val cy = h * 0.52f
        val star = buildRoundedStarPath(cx, cy, outerR = w * 0.36f, innerR = w * 0.19f)

        // Soft die-cut white outline + faint shadow halo
        drawPath(
            path = star,
            color = Color.Black.copy(alpha = 0.08f),
            style = Stroke(width = w * 0.16f, join = StrokeJoin.Round, cap = StrokeCap.Round),
        )
        drawPath(
            path = star,
            color = PureWhiteSurface,
            style = Stroke(width = w * 0.13f, join = StrokeJoin.Round, cap = StrokeCap.Round),
        )
        drawPath(path = star, color = StickerYellow)
        drawPath(
            path = star,
            color = NoteInk.copy(alpha = 0.72f),
            style = Stroke(width = w * 0.025f, join = StrokeJoin.Round, cap = StrokeCap.Round),
        )
        // Little cute smile & eyes
        val eyeR = w * 0.028f
        drawCircle(NoteInk, radius = eyeR, center = Offset(cx - w * 0.075f, cy - w * 0.02f))
        drawCircle(NoteInk, radius = eyeR, center = Offset(cx + w * 0.075f, cy - w * 0.02f))
        // Rosy blush cheeks
        drawCircle(StickerPink.copy(alpha = 0.65f), radius = w * 0.036f, center = Offset(cx - w * 0.125f, cy + w * 0.035f))
        drawCircle(StickerPink.copy(alpha = 0.65f), radius = w * 0.036f, center = Offset(cx + w * 0.125f, cy + w * 0.035f))
        // Smile arc
        drawArc(
            color = NoteInk,
            startAngle = 18f,
            sweepAngle = 144f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.055f, cy + w * 0.005f),
            size = Size(w * 0.11f, w * 0.075f),
            style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
        )
        // Little white twinkle rays top-right
        val rayStroke = Stroke(width = w * 0.042f, cap = StrokeCap.Round)
        drawLine(PureWhiteSurface, Offset(w * 0.76f, h * 0.18f), Offset(w * 0.89f, h * 0.10f), strokeWidth = rayStroke.width, cap = StrokeCap.Round)
        drawLine(PureWhiteSurface, Offset(w * 0.83f, h * 0.28f), Offset(w * 0.96f, h * 0.24f), strokeWidth = rayStroke.width, cap = StrokeCap.Round)
        drawLine(PureWhiteSurface, Offset(w * 0.82f, h * 0.39f), Offset(w * 0.94f, h * 0.42f), strokeWidth = rayStroke.width, cap = StrokeCap.Round)
    }
}

@Composable
fun SweetDaySticker(text: String, scale: Float = 1f) {
    val fontSize = (23f * scale).sp
    Box(contentAlignment = Alignment.Center) {
        // Thick crisp white die-cut backing via offset shadows
        val offsets = listOf(
            Offset(-2f, 0f), Offset(2f, 0f), Offset(0f, -2f), Offset(0f, 2f),
            Offset(-1.6f, -1.6f), Offset(1.6f, -1.6f), Offset(-1.6f, 1.6f), Offset(1.6f, 1.6f),
            Offset(-2.8f, 0.8f), Offset(2.8f, 0.8f), Offset(0f, 2.8f), Offset(0f, -2.8f),
        )
        offsets.forEach { off ->
            Text(
                text = text,
                modifier = Modifier.offset(x = off.x.dp, y = off.y.dp),
                color = PureWhiteSurface,
                fontFamily = QuicksandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = (24f * scale).sp,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = text,
            color = Color(0xFFE996A5),
            fontFamily = QuicksandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            lineHeight = (24f * scale).sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun BubbleTextSticker(text: String, textColor: Color, scale: Float = 1f) {
    Box(
        modifier = Modifier
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .background(PureWhiteSurface, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = textColor,
            fontFamily = QuicksandFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = (18f * scale).sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun DaisySticker(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val cx = w / 2f
        val cy = w / 2f
        val petalDist = w * 0.23f
        val petalR = w * 0.165f
        val whiteR = w * 0.225f
        for (i in 0 until 6) {
            val angle = i * 60.0 * PI / 180.0
            val px = cx + (cos(angle) * petalDist).toFloat()
            val py = cy + (sin(angle) * petalDist).toFloat()
            drawCircle(PureWhiteSurface, radius = whiteR, center = Offset(px, py))
        }
        for (i in 0 until 6) {
            val angle = i * 60.0 * PI / 180.0
            val px = cx + (cos(angle) * petalDist).toFloat()
            val py = cy + (sin(angle) * petalDist).toFloat()
            drawCircle(Color(0xFFFAD1D7), radius = petalR, center = Offset(px, py))
            drawCircle(
                NoteInk.copy(alpha = 0.65f),
                radius = petalR,
                center = Offset(px, py),
                style = Stroke(width = w * 0.022f),
            )
        }
        drawCircle(StickerYellow, radius = w * 0.145f, center = Offset(cx, cy))
        drawCircle(
            NoteInk.copy(alpha = 0.65f),
            radius = w * 0.145f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.022f),
        )
    }
}

@Composable
fun HeartSticker(fillColor: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.50f, h * 0.84f)
            cubicTo(w * 0.08f, h * 0.56f, w * 0.10f, h * 0.14f, w * 0.50f, h * 0.34f)
            cubicTo(w * 0.90f, h * 0.14f, w * 0.92f, h * 0.56f, w * 0.50f, h * 0.84f)
            close()
        }
        drawPath(path, PureWhiteSurface, style = Stroke(width = w * 0.20f, join = StrokeJoin.Round, cap = StrokeCap.Round))
        drawPath(path, fillColor)
        drawPath(path, NoteInk.copy(alpha = 0.68f), style = Stroke(width = w * 0.032f, join = StrokeJoin.Round))
    }
}

@Composable
fun SquiggleSticker(size: Dp) {
    Canvas(modifier = Modifier.size(width = size, height = size * 0.52f)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.78f)
            lineTo(w * 0.24f, h * 0.18f)
            lineTo(w * 0.42f, h * 0.82f)
            lineTo(w * 0.60f, h * 0.22f)
            lineTo(w * 0.77f, h * 0.80f)
            lineTo(w * 0.92f, h * 0.30f)
        }
        drawPath(path, Color.Black.copy(alpha = 0.06f), style = Stroke(width = h * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, PureWhiteSurface, style = Stroke(width = h * 0.20f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, Color(0xFFB5A9B0).copy(alpha = 0.40f), style = Stroke(width = h * 0.03f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
fun SparkleSticker(size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val cx = w * 0.5f
        val cy = w * 0.5f
        val path = Path().apply {
            moveTo(cx, w * 0.10f)
            quadraticTo(cx, cy, w * 0.90f, cy)
            quadraticTo(cx, cy, cx, w * 0.90f)
            quadraticTo(cx, cy, w * 0.10f, cy)
            quadraticTo(cx, cy, cx, w * 0.10f)
            close()
        }
        drawPath(path, PureWhiteSurface, style = Stroke(width = w * 0.16f, join = StrokeJoin.Round))
        drawPath(path, StickerLavender)
        drawPath(path, NoteInk.copy(alpha = 0.6f), style = Stroke(width = w * 0.028f, join = StrokeJoin.Round))
    }
}

@Composable
fun RibbonSticker(size: Dp) {
    Canvas(modifier = Modifier.size(width = size, height = size * 0.68f)) {
        val w = this.size.width
        val h = this.size.height
        val leftLoop = Path().apply {
            moveTo(w * 0.5f, h * 0.5f)
            cubicTo(w * 0.12f, h * 0.08f, w * 0.06f, h * 0.85f, w * 0.5f, h * 0.5f)
            close()
        }
        val rightLoop = Path().apply {
            moveTo(w * 0.5f, h * 0.5f)
            cubicTo(w * 0.88f, h * 0.08f, w * 0.94f, h * 0.85f, w * 0.5f, h * 0.5f)
            close()
        }
        listOf(leftLoop, rightLoop).forEach { p ->
            drawPath(p, PureWhiteSurface, style = Stroke(width = w * 0.10f, join = StrokeJoin.Round))
            drawPath(p, HeartRose.copy(alpha = 0.62f))
            drawPath(p, NoteInk.copy(alpha = 0.6f), style = Stroke(width = w * 0.02f, join = StrokeJoin.Round))
        }
        drawCircle(PureWhiteSurface, radius = w * 0.10f, center = Offset(w * 0.5f, h * 0.5f))
        drawCircle(StickerPink, radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.5f))
    }
}

@Composable
fun CloudSticker(size: Dp) {
    Canvas(modifier = Modifier.size(width = size, height = size * 0.64f)) {
        val w = this.size.width
        val h = this.size.height
        drawCircle(PureWhiteSurface, radius = h * 0.36f, center = Offset(w * 0.30f, h * 0.58f))
        drawCircle(PureWhiteSurface, radius = h * 0.44f, center = Offset(w * 0.52f, h * 0.42f))
        drawCircle(PureWhiteSurface, radius = h * 0.34f, center = Offset(w * 0.72f, h * 0.58f))
        drawRoundRect(
            PureWhiteSurface,
            topLeft = Offset(w * 0.24f, h * 0.50f),
            size = Size(w * 0.52f, h * 0.42f),
        )
        // Little dot eyes
        drawCircle(NoteInk, radius = w * 0.026f, center = Offset(w * 0.43f, h * 0.58f))
        drawCircle(NoteInk, radius = w * 0.026f, center = Offset(w * 0.59f, h * 0.58f))
    }
}

private fun buildRoundedStarPath(cx: Float, cy: Float, outerR: Float, innerR: Float): Path {
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerR else innerR
        val angle = (i * 36.0 - 90.0) * PI / 180.0
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
