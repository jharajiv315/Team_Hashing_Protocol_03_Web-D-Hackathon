package com.aegis.safety.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aegis.safety.ui.theme.AegisColors
import kotlinx.coroutines.delay

@Composable
fun ShieldCheckIcon(
    color: Color = AegisColors.PrimaryNavy,
    size: Dp = 28.dp,
    strokeWidth: Dp = 2.2.dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            lineTo(w * 0.86f, h * 0.22f)
            lineTo(w * 0.86f, h * 0.50f)
            cubicTo(w * 0.86f, h * 0.72f, w * 0.69f, h * 0.86f, w * 0.50f, h * 0.94f)
            cubicTo(w * 0.31f, h * 0.86f, w * 0.14f, h * 0.72f, w * 0.14f, h * 0.50f)
            lineTo(w * 0.14f, h * 0.22f)
            close()
        }
        drawPath(
            path = shield,
            color = color,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val check = Path().apply {
            moveTo(w * 0.33f, h * 0.50f)
            lineTo(w * 0.46f, h * 0.63f)
            lineTo(w * 0.69f, h * 0.39f)
        }
        drawPath(
            path = check,
            color = color,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun PaperPlaneIcon(color: Color = Color.White, size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val p = Path().apply {
            moveTo(w * 0.88f, h * 0.12f)
            lineTo(w * 0.10f, h * 0.44f)
            lineTo(w * 0.44f, h * 0.58f)
            lineTo(w * 0.58f, h * 0.90f)
            close()
        }
        drawPath(
            path = p,
            color = color,
            style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = color,
            start = Offset(w * 0.44f, h * 0.58f),
            end = Offset(w * 0.88f, h * 0.12f),
            strokeWidth = 1.7.dp.toPx()
        )
    }
}

@Composable
fun PeopleCircleIcon(color: Color = AegisColors.MintIcon, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = 1.8.dp.toPx()
        // Left person
        drawCircle(color, radius = w * 0.13f, center = Offset(w * 0.36f, h * 0.34f), style = Stroke(s))
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.12f, h * 0.56f),
            size = Size(w * 0.48f, h * 0.42f),
            style = Stroke(s, cap = StrokeCap.Round)
        )
        // Right person
        drawCircle(color, radius = w * 0.11f, center = Offset(w * 0.68f, h * 0.38f), style = Stroke(s))
        drawArc(
            color = color,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.48f, h * 0.58f),
            size = Size(w * 0.42f, h * 0.38f),
            style = Stroke(s, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun MedicalPulseIcon(color: Color = AegisColors.LavenderIcon, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.08f, h * 0.55f)
            lineTo(w * 0.28f, h * 0.55f)
            lineTo(w * 0.40f, h * 0.22f)
            lineTo(w * 0.54f, h * 0.80f)
            lineTo(w * 0.68f, h * 0.42f)
            lineTo(w * 0.76f, h * 0.55f)
            lineTo(w * 0.92f, h * 0.55f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun CalculatorTileIcon(color: Color = Color(0xFF9A5B25), size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = 1.7.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.18f, h * 0.10f),
            size = Size(w * 0.64f, h * 0.80f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(s)
        )
        drawRect(
            color = color.copy(alpha = 0.25f),
            topLeft = Offset(w * 0.28f, h * 0.22f),
            size = Size(w * 0.44f, h * 0.16f)
        )
        val cols = listOf(0.32f, 0.50f, 0.68f)
        val rows = listOf(0.52f, 0.68f)
        rows.forEach { ry ->
            cols.forEach { cx ->
                drawCircle(color = color, radius = 1.5.dp.toPx(), center = Offset(w * cx, h * ry))
            }
        }
    }
}

@Composable
fun FingerprintSosIcon(color: Color = AegisColors.RoseBtnText, size: Dp = 22.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f
        val s = 1.6.dp.toPx()
        drawArc(color, -140f, 250f, false, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 1.8f), style = Stroke(s, cap = StrokeCap.Round))
        drawArc(color, -120f, 230f, false, Offset(c.x - r * 0.62f, c.y - r * 0.62f), Size(r * 1.24f, r * 1.24f), style = Stroke(s, cap = StrokeCap.Round))
        drawArc(color, -90f, 200f, false, Offset(c.x - r * 0.34f, c.y - r * 0.34f), Size(r * 0.68f, r * 0.68f), style = Stroke(s, cap = StrokeCap.Round))
    }
}

@Composable
fun MotionWaveIcon(color: Color = AegisColors.SosRed, size: Dp = 28.dp) {
    Canvas(modifier = Modifier.size(width = size * 1.4f, height = size)) {
        val heights = listOf(0.25f, 0.55f, 0.92f, 0.45f, 0.80f, 0.35f)
        val barW = 2.8.dp.toPx()
        val gap = (this.size.width - barW * heights.size) / (heights.size - 1)
        heights.forEachIndexed { idx, frac ->
            val x = idx * (barW + gap) + barW / 2f
            val h = this.size.height * frac
            val top = (this.size.height - h) / 2f
            drawLine(
                color = color,
                start = Offset(x, top),
                end = Offset(x, top + h),
                strokeWidth = barW,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Clean stylized circular portrait avatar matching the warm tone of the mockup.
 */
@Composable
fun ContactAvatar(
    name: String,
    size: Dp = 44.dp,
    borderColor: Color = Color.White,
    borderWidth: Dp = 2.dp
) {
    val palette = when {
        name.contains("Mum", ignoreCase = true) -> Pair(Color(0xFFFDE6D8), Color(0xFF8C4A27))
        name.contains("Aarav", ignoreCase = true) -> Pair(Color(0xFFDBEAFE), Color(0xFF1E40AF))
        name.contains("Riya", ignoreCase = true) -> Pair(Color(0xFFDCFCE7), Color(0xFF166534))
        name.contains("Priya", ignoreCase = true) -> Pair(Color(0xFFFCE7F3), Color(0xFF9D174D))
        else -> Pair(Color(0xFFE0E7FF), Color(0xFF3730A3))
    }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "A"

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.first)
            .border(borderWidth, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // Minimal friendly portrait silhouette + initial
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            drawCircle(
                color = palette.second.copy(alpha = 0.16f),
                radius = w * 0.22f,
                center = Offset(w * 0.5f, h * 0.38f)
            )
            drawArc(
                color = palette.second.copy(alpha = 0.18f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.16f, h * 0.62f),
                size = Size(w * 0.68f, h * 0.55f)
            )
        }
        Text(
            text = initial,
            color = palette.second,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.38f).sp
        )
    }
}

/**
 * Tactile "Hold for SOS" button matching the blush-rose pill button in the mockup.
 * Press & hold 900ms triggers SOS cleanly; a quick tap triggers a subtle hint or test prompt.
 */
@Composable
fun HoldForSosButton(
    onSosTriggered: () -> Unit,
    modifier: Modifier = Modifier
) {
    var holding by remember { mutableStateOf(false) }
    var showTapHint by remember { mutableStateOf(false) }
    val fillFraction by animateFloatAsState(
        targetValue = if (holding) 1f else 0f,
        animationSpec = tween(durationMillis = if (holding) 900 else 180),
        label = "holdSosFill"
    )

    LaunchedEffect(holding) {
        if (holding) {
            delay(900L)
            if (holding) {
                holding = false
                onSosTriggered()
            }
        }
    }

    LaunchedEffect(showTapHint) {
        if (showTapHint) {
            delay(1800L)
            showTapHint = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(AegisColors.RoseBtnBg)
            .border(1.dp, AegisColors.SosRed.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        holding = true
                        val released = tryAwaitRelease()
                        if (released && holding) {
                            holding = false
                            showTapHint = true
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        if (fillFraction > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFraction)
                    .height(54.dp)
                    .align(Alignment.CenterStart)
                    .background(AegisColors.SosRed.copy(alpha = 0.24f))
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            FingerprintSosIcon(color = AegisColors.RoseBtnText, size = 22.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = when {
                    holding -> "Keep holding for SOS..."
                    showTapHint -> "Press & hold 1 sec for SOS"
                    else -> "Hold for SOS"
                },
                color = AegisColors.RoseBtnText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
        }
    }
}
