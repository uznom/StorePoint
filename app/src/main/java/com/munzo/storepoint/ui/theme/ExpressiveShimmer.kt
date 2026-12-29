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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.HeroCard

/**
 * Theme-aware diagonal gradient shimmer brush built from M3 surface container tokens.
 * Collapses to a calm static tonal brush when [LocalReduceMotion] is active.
 */
@Composable
fun rememberExpressiveShimmerBrush(): Brush {
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val base = MaterialTheme.colorScheme.surfaceContainerHighest
    val highlight = MaterialTheme.colorScheme.surfaceContainerLow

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
    val infiniteTransition = rememberInfiniteTransition(label = "expressive_shimmer")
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

/**
 * Reusable shimmer row skeleton for receipts, suppliers, purchase orders, and audit logs.
 */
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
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
                        .size(40.dp)
                        .background(brush, CircleShape)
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
                        .background(brush, RoundedCornerShape(6.dp))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(11.dp)
                        .background(brush, RoundedCornerShape(5.dp))
                )
            }
            if (showTrailingAmount) {
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(18.dp)
                        .background(brush, RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

/**
 * Reusable shimmer KPI strip for dashboard/analytics loading placeholders.
 */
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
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
                        .background(brush, RoundedCornerShape(6.dp))
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .background(brush, RoundedCornerShape(10.dp))
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(22.dp)
                    .background(brush, RoundedCornerShape(8.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.35f)
                    .height(10.dp)
                    .background(brush, RoundedCornerShape(5.dp))
            )
        }
    }
}
