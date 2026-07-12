package com.oneandonly.dsagym.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.oneandonly.dsagym.games.common.MasteryLevel
import com.oneandonly.dsagym.ui.theme.AppTheme

/** One hue, gaining strength. Mastery is the only tonal jump, so it reads as an arrival. */
@Composable
fun levelColor(level: MasteryLevel): Color {
    val p = AppTheme.progress
    return when (level) {
        MasteryLevel.UNTOUCHED -> p.untouched
        MasteryLevel.WARMING -> p.early
        MasteryLevel.BUILDING -> p.mid
        MasteryLevel.STRONG -> p.strong
        MasteryLevel.AUTOMATIC -> p.mastered
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    level: MasteryLevel,
    size: Dp = 48.dp,
    stroke: Dp = 3.dp,
    centerLabel: String? = null
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "ring"
    )
    val track = AppTheme.progress.untouched
    val color = levelColor(level)

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
        Canvas(modifier = Modifier.size(size)) {
            val px = stroke.toPx()
            val inset = px / 2
            val arc = Size(this.size.width - px, this.size.height - px)

            drawArc(
                color = track,
                startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(inset, inset), size = arc,
                style = Stroke(width = px, cap = StrokeCap.Round)
            )
            if (animated > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f, sweepAngle = 360f * animated, useCenter = false,
                    topLeft = Offset(inset, inset), size = arc,
                    style = Stroke(width = px, cap = StrokeCap.Round)
                )
            }
        }
        if (centerLabel != null) {
            Text(
                centerLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Flat, thin, quiet. The old thick neon pill was doing the shouting. */
@Composable
fun CalmBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 4.dp
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "bar"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(2.dp))
            .background(AppTheme.progress.untouched)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
    }
}
