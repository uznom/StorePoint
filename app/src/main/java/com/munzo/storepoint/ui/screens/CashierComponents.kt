package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.ExpressiveMorphingLoader
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.rememberExpressiveShimmerBrush

/**
 * Theme-aware diagonal gradient shimmer skeleton matching the exact shape & intrinsic height
 * of [CashierProductGridTile] so catalog grids never jump when real products load.
 */
@Composable
fun ShimmerProductCard() {
    val brush = rememberExpressiveShimmerBrush()

    HeroCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(132.dp),
        shape = HeroUITheme.radius.lg,
        colors = HyperOsCardDefaults.cardColors(
            containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
        ),
        elevation = HyperOsCardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Category tag + stock pill row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(20.dp)
                        .background(brush, RoundedCornerShape(8.dp))
                )
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(20.dp)
                        .background(brush, RoundedCornerShape(8.dp))
                )
            }

            // Two-line name bar matching the real card's fixed 2-line title
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(brush, RoundedCornerShape(6.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(14.dp)
                    .background(brush, RoundedCornerShape(6.dp))
            )

            // Simulated Price Bar
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(18.dp)
                    .background(brush, RoundedCornerShape(6.dp))
            )
        }
    }
}

/**
 * Delegates to the native Material 3 Expressive 1.5.0 shape-morphing loader
 * (with clean fallback when [LocalReduceMotion] is active).
 */
@Composable
fun ExpressiveLoadingIndicator(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        ExpressiveMorphingLoader(
            size = 64.dp,
            label = null
        )
    }
}
