# StorePoint — Material 3 Expressive Design System Notes

Updated: 2026-12-27 · Target: Material 3 Expressive (`androidx.compose.material3:material3:1.5.0-alpha17`, Compose BOM `2026.06.01`, `androidx.graphics:graphics-shapes:1.1.0`)

## 1. Design Token Set (single source of truth)

| Token group | File | Contents |
|---|---|---|
| Shape scale | `ui/theme/Shape.kt` | Expressive `Shapes` + `ExpressiveShapeKind` (`SQUIRCLE`, `CIRCLE`, `PILL`, `COOKIE`, `CLOVER`, `HEXAGON`, `ARCH`, etc.) built on public `MaterialShapes` presets (`Square`, `Circle`, `Pill`, `Cookie9Sided`, `Clover4Leaf`, `Gem`, `Arch`) and `androidx.graphics:graphics-shapes:1.1.0` `RoundedPolygon` with spring morphing via `rememberExpressiveShape` / `expressiveMorphShape` / `rememberMorphShape`. |
| Motion | `ui/theme/ExpressiveMotion.kt` | Spring roles (`fastSpatial`, `defaultEffects`, `tactileStretchSpring`, etc.) honoring `LocalReduceMotion` (wired to system animator duration scale = 0). |
| Loaders | `ui/theme/ExpressiveLoaders.kt` | Native M3E `1.5.0-alpha17` `ContainedLoadingIndicator`, `LoadingIndicator` (`ExpressiveInlineLoadingIndicator`), `LinearWavyProgressIndicator` (`ExpressiveSquiggleLinearProgress`), and `CircularWavyProgressIndicator` (`ExpressiveSquiggleCircularProgress`), with clean fallbacks under `LocalReduceMotion`. |
| Color | `ui/theme/Color.kt` | Material You dynamic color (API 31+) with light/dark fallback palettes, surface container tiers, semantic success/warning/info roles, and POS channel accents (GCash, Maya, Load, Credit). |
| Type | `ui/theme/Type.kt` | Full 30-role M3E typography scale (15 baseline + 15 emphasized roles via `ExpressiveType`) backed by bundled static `plus_jakarta_sans.ttf` and `inter.ttf` (with orphaned `STAT` v1.1 tables stripped for full Android compatibility) and `tabular` (`tnum`) figures for aligned POS totals. |
| Tactile / Micro-interactions | `ui/theme/MicroInteractions.kt` | `TactileHapticRole` dispatcher, `Modifier.springStretchPress`, `Modifier.elasticValuePop`, and `Modifier.celebratePulse`. |
| Adaptive | `ui/layout/AdaptiveLayout.kt` | `WindowLayout` (`Compact` / `Medium` / `Expanded`) and `LocalAdaptiveMetrics` driving split-pane POS, `NavigationRail` vs bottom bar, and dialog sizing. |

## 2. Core UI Component Systems

- **`Hero*` Expressive Primitives** (`ui/components/HeroUIComponents.kt`, `HeroInputsAndModals.kt`): `HeroButton` (press-state corner morphing `28dp -> 12dp`), `HeroOutlinedButton`, `HeroCard`, `HeroChip`, `HeroFilterChip`, `HeroInput`, `HeroDivider`, and `HeroSpinner` (`ExpressiveInlineLoadingIndicator`).
- **Expressive Overlays & Navigation** (`ui/components/ExpressiveOverlays.kt`, `ExpressiveNavigationControls.kt`): `ExpressiveDialog`, empty states with `MaterialShapes` backdrops, `ExpressiveLoadingIndicator`, and adaptive controls with enforced `>=48dp` minimum touch targets.
- **Top-Anchored Event Banners** (`ui/components/StorePointUiEventHost.kt`): Severity-styled snackbar host docked at `TopCenter` below the status bar so bottom checkout and dialog action buttons are never covered or blocked.

## 3. Startup & Safe-Mode Isolation

- `StartupLoadingView` (during `Preflight`) and `StartupSafeModeScreen` intentionally use **stock `MaterialTheme`** (no custom fonts, `HeroUITheme`, or expressive animations) so recovery always renders cleanly even if a theme or subsystem fails.
- All expressive loaders and polygon morphs are continuously verified under `GraphicsMode.NATIVE` with `LocalReduceMotion = false` in `ExpressiveNativeMotionDebugTest`.
