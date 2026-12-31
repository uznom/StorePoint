package com.munzo.storepoint.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.circle
import androidx.graphics.shapes.pill
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.star

/**
 * Pure Compose shape scale modeled on Xiaomi HyperOS continuous squircles (zero Material 3 dependency).
 */
@Immutable
data class StorePointShapes(
    val extraSmall: Shape,
    val small: Shape,
    val medium: Shape,
    val large: Shape,
    val largeIncreased: Shape,
    val extraLarge: Shape,
    val extraLargeIncreased: Shape,
    val extraExtraLarge: Shape
)

val ExpressiveShapes = StorePointShapes(
    extraSmall = HyperOsSquircleShape(6.dp),
    small = HyperOsSquircleShape(10.dp),
    medium = HyperOsSquircleShape(14.dp),
    large = HyperOsSquircleShape(18.dp),
    largeIncreased = HyperOsSquircleShape(20.dp),
    extraLarge = HyperOsSquircleShape(24.dp),
    extraLargeIncreased = HyperOsSquircleShape(28.dp),
    extraExtraLarge = HyperOsSquircleShape(36.dp)
)

val ExpressiveLargeIncreasedShape = HyperOsSquircleShape(20.dp)
val ExpressiveExtraLargeIncreasedShape = HyperOsSquircleShape(28.dp)
val ExpressiveExtraExtraLargeShape = HyperOsSquircleShape(36.dp)

val ExpressiveAsymmetricShape = RoundedCornerShape(
    topStart = 24.dp, bottomEnd = 24.dp, topEnd = 12.dp, bottomStart = 12.dp
)
val ExpressiveButtonShape = HyperOsSquircleShape(16.dp)
val ExpressiveCardShape = HyperOsSquircleShape(18.dp)
val ExpressiveSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val ExpressiveSmallCardShape = HyperOsSquircleShape(12.dp)
val ExpressiveLargeCardShape = HyperOsSquircleShape(22.dp)
val ExpressiveBottomSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val ExpressiveDialogShape = HyperOsSquircleShape(24.dp)
val ExpressiveSearchBarShape = RoundedCornerShape(999.dp)
val ExpressiveChipShape = HyperOsSquircleShape(12.dp)
val ExpressiveFabShape = HyperOsSquircleShape(18.dp)

enum class ExpressiveShapeKind {
    SQUIRCLE,
    CIRCLE,
    PILL,
    CutCornerPill,
    COOKIE,
    CLOVER,
    HEXAGON,
    SQUARE,
    ARCH
}

/** Builds clean rounded polygons using `androidx.graphics.shapes` (zero Material 3 dependency). */
fun expressivePolygon(kind: ExpressiveShapeKind): RoundedPolygon = when (kind) {
    ExpressiveShapeKind.SQUIRCLE -> RoundedPolygon.rectangle(
        width = 2f, height = 2f, rounding = CornerRounding(0.45f, 0.75f)
    )
    ExpressiveShapeKind.CIRCLE -> RoundedPolygon.circle(numVertices = 16)
    ExpressiveShapeKind.PILL -> RoundedPolygon.pill(width = 2f, height = 1.2f)
    ExpressiveShapeKind.CutCornerPill -> RoundedPolygon(
        vertices = floatArrayOf(
            -1f, -0.45f, -0.45f, -1f, 0.45f, -1f, 1f, -0.45f,
            1f, 0.45f, 0.45f, 1f, -0.45f, 1f, -1f, 0.45f
        ),
        rounding = CornerRounding(0.35f, 0.6f),
        centerX = 0f,
        centerY = 0f
    )
    ExpressiveShapeKind.COOKIE -> RoundedPolygon.star(
        numVerticesPerRadius = 9,
        innerRadius = 0.82f,
        rounding = CornerRounding(0.45f, 0.65f)
    )
    ExpressiveShapeKind.CLOVER -> RoundedPolygon.star(
        numVerticesPerRadius = 4,
        innerRadius = 0.76f,
        rounding = CornerRounding(0.55f, 0.8f)
    )
    ExpressiveShapeKind.HEXAGON -> RoundedPolygon(
        numVertices = 6,
        rounding = CornerRounding(0.35f, 0.6f)
    )
    ExpressiveShapeKind.SQUARE -> RoundedPolygon.rectangle(
        width = 2f, height = 2f, rounding = CornerRounding(0.35f, 0.1f)
    )
    ExpressiveShapeKind.ARCH -> RoundedPolygon.rectangle(
        width = 2f, height = 2f, rounding = CornerRounding(0.55f, 0.6f)
    )
}

@Composable
fun rememberExpressiveShape(kind: ExpressiveShapeKind): Shape =
    remember(kind) {
        when (kind) {
            ExpressiveShapeKind.SQUIRCLE -> HyperOsSquircleShape(14.dp)
            ExpressiveShapeKind.CIRCLE -> RoundedCornerShape(percent = 50)
            ExpressiveShapeKind.PILL -> RoundedCornerShape(percent = 50)
            else -> expressivePolygon(kind).asComposeShape()
        }
    }

class MorphShape(
    private val morph: Morph,
    private val progress: Float,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val bounds = morph.calculateMaxBounds()
        val minX = bounds[0]; val minY = bounds[1]
        val maxX = bounds[2]; val maxY = bounds[3]
        val srcW = (maxX - minX).coerceAtLeast(1e-4f)
        val srcH = (maxY - minY).coerceAtLeast(1e-4f)
        val scaleX = size.width / srcW
        val scaleY = size.height / srcH

        val path = Path()
        var started = false
        morph.forEachCubic(progress) { cubic ->
            val p0 = Offset((cubic.anchor0X - minX) * scaleX, (cubic.anchor0Y - minY) * scaleY)
            val p1 = Offset((cubic.control0X - minX) * scaleX, (cubic.control0Y - minY) * scaleY)
            val p2 = Offset((cubic.control1X - minX) * scaleX, (cubic.control1Y - minY) * scaleY)
            val p3 = Offset((cubic.anchor1X - minX) * scaleX, (cubic.anchor1Y - minY) * scaleY)
            if (!started) {
                path.moveTo(p0.x, p0.y); started = true
            }
            path.cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

fun RoundedPolygon.asComposeShape(): MorphShape =
    MorphShape(Morph(this, RoundedPolygon(this)), 0f)

fun expressiveMorphShape(from: ExpressiveShapeKind, to: ExpressiveShapeKind, progress: Float): MorphShape =
    MorphShape(Morph(expressivePolygon(from), expressivePolygon(to)), progress)

@Composable
fun rememberMorphShape(
    target: ExpressiveShapeKind,
    initial: ExpressiveShapeKind = ExpressiveShapeKind.SQUIRCLE,
    reduceMotion: Boolean = false,
): Shape {
    val targetPolygon = remember(target) { expressivePolygon(target) }
    val startPolygon = remember(initial) { expressivePolygon(initial) }
    val morph = remember(startPolygon, targetPolygon) { Morph(startPolygon, targetPolygon) }
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "morphProgress"
    )
    return remember(morph, progress) { MorphShape(morph, progress) }
}
