package com.aurorafairbanks.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.HourScore
import com.aurorafairbanks.app.ui.theme.AuroraPalette
import com.aurorafairbanks.app.ui.theme.LocalPalette
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

fun chanceColor(p: AuroraPalette, pct: Int): Color = when {
    pct >= 50 -> p.green
    pct >= 30 -> p.teal
    pct >= 15 -> p.violet
    else -> p.textDim
}

private data class Star(val x: Float, val y: Float, val r: Float, val a: Float)

/**
 * Night sky with drifting aurora curtains. With [animated] off, or in night-vision mode,
 * it's drawn once and no animation frames run at all.
 */
@Composable
fun AuroraSky(modifier: Modifier = Modifier, intensity: Float = 1f, animated: Boolean = true) {
    val p = LocalPalette.current
    val stars = remember {
        val rnd = Random(64)
        List(70) { Star(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 1.4f, 0.25f + rnd.nextFloat() * 0.6f) }
    }
    // Read only inside the draw block, so animation never triggers recomposition.
    val phaseState: State<Float> = if (animated && !p.isRed) {
        rememberInfiniteTransition(label = "sky").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(16_000, easing = LinearEasing), RepeatMode.Reverse),
            label = "phase",
        )
    } else {
        remember { mutableFloatStateOf(0.35f) }
    }
    Canvas(modifier.fillMaxSize()) {
        val phase = phaseState.value
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(listOf(p.bgTop, p.bg, p.bg), startY = 0f, endY = h))
        if (p.isRed) return@Canvas

        stars.forEach { s ->
            drawCircle(Color.White.copy(alpha = s.a * 0.8f), radius = s.r, center = Offset(s.x * w, s.y * h * 0.55f))
        }

        fun glow(cx: Float, cy: Float, r: Float, c: Color) {
            drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), center = Offset(cx, cy), radius = r), radius = r, center = Offset(cx, cy))
        }
        glow(w * (0.15f + 0.35f * phase), h * 0.10f, w * 0.80f, p.green.copy(alpha = 0.16f * intensity))
        glow(w * (0.90f - 0.30f * phase), h * 0.04f, w * 0.65f, p.violet.copy(alpha = 0.18f * intensity))

        // Two wavy curtains.
        val t = phase * 2f * PI.toFloat()
        fun curtain(top: Float, bottom: Float, waves: Float, shift: Float, c: Color) {
            val path = Path()
            val steps = 48
            for (i in 0..steps) {
                val x = w * i / steps
                val y = h * (top + 0.035f * sin(i.toFloat() / steps * waves * 2f * PI.toFloat() + t + shift))
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            for (i in steps downTo 0) {
                val x = w * i / steps
                val y = h * (bottom + 0.05f * sin(i.toFloat() / steps * (waves + 0.7f) * 2f * PI.toFloat() + t * 1.3f + shift))
                path.lineTo(x, y)
            }
            path.close()
            drawPath(
                path,
                Brush.verticalGradient(
                    listOf(Color.Transparent, c.copy(alpha = 0.30f * intensity), c.copy(alpha = 0.05f * intensity)),
                    startY = h * (top - 0.05f), endY = h * (bottom + 0.06f),
                ),
            )
        }
        curtain(0.10f, 0.26f, 1.3f, 0f, p.green)
        curtain(0.05f, 0.17f, 1.8f, 1.7f, p.violet)
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(26.dp)
    val color = p.surface.copy(alpha = 0.78f)
    val border = BorderStroke(1.dp, p.outline)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
            Column(Modifier.padding(18.dp), content = content)
        }
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = color, border = border) {
            Column(Modifier.padding(18.dp), content = content)
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = LocalPalette.current.textDim) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color, modifier = modifier)
}

@Composable
fun Pill(text: String, color: Color = LocalPalette.current.textDim, icon: ImageVector? = null) {
    val p = LocalPalette.current
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = if (p.isRed) p.text else color, maxLines = 1)
    }
}

@Composable
fun FactorTile(
    icon: ImageVector,
    title: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    accent: Color = LocalPalette.current.teal,
) {
    val p = LocalPalette.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = p.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, p.outline),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(title, style = MaterialTheme.typography.labelMedium, color = p.textDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = p.text, maxLines = 1)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = p.textDim, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** 270° gauge with an aurora gradient sweep. */
@Composable
fun ChanceRing(
    chance: Int,
    diameter: Dp,
    stroke: Dp = 16.dp,
    caption: String? = null,
) {
    val p = LocalPalette.current
    val progress by animateFloatAsState(
        targetValue = chance.coerceIn(0, 100) / 100f,
        animationSpec = tween(1200, easing = FastOutSlowInEasing),
        label = "ring",
    )
    Box(Modifier.size(diameter), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val arcSize = Size(size.width - sw, size.height - sw)
            drawArc(
                color = p.outline, startAngle = 135f, sweepAngle = 270f, useCenter = false,
                topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw, cap = StrokeCap.Round),
            )
            rotate(degrees = 90f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to p.violet,
                        0.25f to p.violet,
                        0.5f to p.teal,
                        0.85f to p.green,
                        1.0f to p.violet,
                    ),
                    startAngle = 45f, sweepAngle = 270f * progress, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${(progress * 100).roundToInt()}%",
                fontSize = (diameter.value * 0.27f).sp,
                fontWeight = FontWeight.Light,
                color = p.text,
                letterSpacing = (-1).sp,
            )
            if (caption != null) {
                Text(caption, style = MaterialTheme.typography.labelMedium, color = p.textDim, textAlign = TextAlign.Center)
            }
        }
    }
}

/** Bar chart of viewing chance per hour. */
@Composable
fun HourlyBars(hours: List<HourScore>, modifier: Modifier = Modifier, height: Dp = 150.dp) {
    val p = LocalPalette.current
    if (hours.isEmpty()) {
        Text("It doesn't get dark enough this night.", color = p.textDim, style = MaterialTheme.typography.bodyMedium)
        return
    }
    val every = if (hours.size > 14) 3 else 2
    Row(
        modifier = modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        hours.forEachIndexed { i, h ->
            val pct = h.percent
            val c = chanceColor(p, pct)
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight((pct / 100f).coerceIn(0.03f, 1f) * 0.80f)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                        .background(Brush.verticalGradient(listOf(c, c.copy(alpha = 0.25f)))),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (i % every == 0) Fairbanks.shortHour(h.time) else "",
                    fontSize = 9.sp, color = p.textDim, maxLines = 1, softWrap = false,
                )
            }
        }
    }
}
