package com.munzo.storepoint.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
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

// ---------------------------------------------------------------- Material 3 Expressive 1.5.0 corner tokens

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    largeIncreased = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(48.dp)
)

val ExpressiveLargeIncreasedShape = RoundedCornerShape(20.dp)
val ExpressiveExtraLargeIncreasedShape = RoundedCornerShape(32.dp)
val ExpressiveExtraExtraLargeShape = RoundedCornerShape(48.dp)

val ExpressiveAsymmetricShape = RoundedCornerShape(
    topStart = 28.dp, bottomEnd = 28.dp, topEnd = 12.dp, bottomStart = 12.dp
)
val ExpressiveButtonShape = RoundedCornerShape(20.dp)
val ExpressiveCardShape = RoundedCornerShape(24.dp)

val ExpressiveSheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
val ExpressiveSmallCardShape = RoundedCornerShape(12.dp)
val ExpressiveLargeCardShape = RoundedCornerShape(28.dp)
val ExpressiveBottomSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val ExpressiveDialogShape = RoundedCornerShape(28.dp)
val ExpressiveSearchBarShape = RoundedCornerShape(28.dp)
val ExpressiveChipShape = RoundedCornerShape(12.dp)
val ExpressiveFabShape = RoundedCornerShape(20.dp)

// ---------------------------------------------------------------- polygon presets (M3E 1.5.0 MaterialShapes)

/** Expressive polygon shape vocabulary aligned with Material 3 Expressive 1.5.0. */
enum class ExpressiveShapeKind {
    /** Soft squircle — default expressive container shape. */
    SQUIRCLE,

    /** Perfect circle. */
    CIRCLE,

    /** Pill / stadium. */
    PILL,

    /** Cut-corner pill — top-left & bottom-right rounded, top-right & bottom-left sharp. */
    CutCornerPill,

    /** 9-sided "cookie" with heavy rounding — hero emphasis shape. */
    COOKIE,

    /** 4-leaf clover — celebratory / success emphasis shape. */
    CLOVER,

    /** 6-sided soft hexagon — secondary container accent. */
    HEXAGON,

    /** Smooth square. */
    SQUARE,

    /** Architectural arch — hero illustration framing. */
    ARCH
}

/** Builds the named expressive polygon in a normalized box, preferring MaterialShapes 1.5.0 presets. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun expressivePolygon(kind: ExpressiveShapeKind): RoundedPolygon = when (kind) {
    ExpressiveShapeKind.SQUIRCLE -> MaterialShapes.Square
    ExpressiveShapeKind.CIRCLE -> MaterialShapes.Circle
    ExpressiveShapeKind.PILL -> MaterialShapes.Pill
    ExpressiveShapeKind.CutCornerPill -> {
        RoundedPolygon(
            vertices = floatArrayOf(
                -1f, -0.45f,
                -0.45f, -1f,
                 0.45f, -1f,
                 1f, -0.45f,
                 1f,  0.45f,
                 0.45f,  1f,
                -0.45f,  1f,
                -1f,  0.45f
            ),
            rounding = CornerRounding(0.35f, 0.6f),
            perVertexRounding = listOf(
                CornerRounding(0.42f, 0.75f),
                CornerRounding(0.42f, 0.75f),
                CornerRounding(0f),
                CornerRounding(0f),
                CornerRounding(0.42f, 0.75f),
                CornerRounding(0.42f, 0.75f),
                CornerRounding(0f),
                CornerRounding(0f)
            ),
            centerX = 0f,
            centerY = 0f
        )
    }
    ExpressiveShapeKind.COOKIE -> MaterialShapes.Cookie9Sided
    ExpressiveShapeKind.CLOVER -> MaterialShapes.Clover4Leaf
    ExpressiveShapeKind.HEXAGON -> MaterialShapes.Gem
    ExpressiveShapeKind.SQUARE -> RoundedPolygon.rectangle(
        width = 2f, height = 2f, rounding = CornerRounding(0.35f, 0.1f)
    )
    ExpressiveShapeKind.ARCH -> MaterialShapes.Arch
}

/** Returns a cached Compose [Shape] for a Material 3 Expressive 1.5.0 polygon preset. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberExpressiveShape(kind: ExpressiveShapeKind): Shape =
    remember(kind) { expressivePolygon(kind) }.toShape()

/**
 * A Compose [Shape] that renders the supplied [Morph] at a given [progress] (0..1).
 */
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

/** Convenience: renders a static polygon as a Compose shape (via identity morph). */
fun RoundedPolygon.asComposeShape(): MorphShape =
    MorphShape(Morph(this, RoundedPolygon(this)), 0f)

/** Convenience: renders an animated morph between two polygons. */
fun expressiveMorphShape(from: ExpressiveShapeKind, to: ExpressiveShapeKind, progress: Float): MorphShape =
    MorphShape(Morph(expressivePolygon(from), expressivePolygon(to)), progress)

/**
 * Remembers and spring-animates a shape morph from [initial] to [target]. When
 * reduce-motion is enabled the transition snaps instantly (no animation).
 */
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
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.72f, stiffness = 420f)
        },
        label = "morphProgress"
    )
    return remember(morph, progress) { MorphShape(morph, progress) }
}
