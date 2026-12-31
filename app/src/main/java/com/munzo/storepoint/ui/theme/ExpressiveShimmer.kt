package com.munzo.storepoint.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.HeroCard

@Composable
fun rememberExpressiveShimmerBrush(): Brush {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val base = HyperOsTheme.colorScheme.surfaceContainerHighest
    val highlight = HyperOsTheme.colorScheme.surface

    if (reduceMotion) {
        return Brush.linearGradient(
            colors = listOf(base.copy(alpha = 0.72f), base.copy(alpha = 0.72f))
        )
    }

    val duration = when (intensity) {
        MotionIntensity.SUBTLE -> 1400
        MotionIntensity.EXPRESSIVE -> 1100
        MotionIntensity.PLAYFUL -> 900
    }
    val infiniteTransition = rememberInfiniteTransition(label = "hyperos_shimmer")
    val progress by infiniteTransition.animateFloat(
        initialValue = -400f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(progress, progress * 0.35f),
        end = Offset(progress + 340f, progress * 0.35f + 220f)
    )
}

@Composable
fun ShimmerListRowSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 76.dp,
    showLeadingAvatar: Boolean = true,
    showTrailingAmount: Boolean = true
) {
    val brush = rememberExpressiveShimmerBrush()

    HeroCard(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = HyperOsSquircleShape(16.dp),
        backgroundColor = HyperOsTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showLeadingAvatar) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(brush, HyperOsSquircleShape(11.dp))
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(14.dp)
                        .background(brush, HyperOsSquircleShape(6.dp))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(11.dp)
                        .background(brush, HyperOsSquircleShape(5.dp))
                )
            }
            if (showTrailingAmount) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(18.dp)
                        .background(brush, HyperOsSquircleShape(8.dp))
                )
            }
        }
    }
}

@Composable
fun ShimmerKpiCardSkeleton(
    modifier: Modifier = Modifier,
    height: Dp = 104.dp
) {
    val brush = rememberExpressiveShimmerBrush()

    HeroCard(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = HyperOsSquircleShape(18.dp),
        backgroundColor = HyperOsTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(12.dp)
                        .background(brush, HyperOsSquircleShape(6.dp))
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(brush, HyperOsSquircleShape(10.dp))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(22.dp)
                    .background(brush, HyperOsSquircleShape(8.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(10.dp)
                    .background(brush, HyperOsSquircleShape(5.dp))
            )
        }
    }
}
