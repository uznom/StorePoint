package com.munzo.storepoint.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Light Scheme — Xiaomi HyperOS 2.0 Pure Neutral Canvas + Xiaomi Blue (WCAG AA tuned)
// #145ED6 meets >= 4.5:1 on white (#FFFFFF), light canvas (#F7F7F7), and container high (#EBECEF),
// while #3482FF delivers authentic Xiaomi Blue decorative accents and highlights.
val BluePrimary = Color(0xFF145ED6)
val XiaomiBlueAccent = Color(0xFF3482FF)
val BlueSecondary = Color(0xFF2B6FE0)
val BlueTertiary = Color(0xFF6D4AFF)

val PrimaryContainerLight = Color(0xFFEBF3FF)
val OnPrimaryContainerLight = Color(0xFF0D3B8E)
val SecondaryContainerLight = Color(0xFFEDF4FF)
val OnSecondaryContainerLight = Color(0xFF1A3A75)
val TertiaryContainerLight = Color(0xFFEEEAFF)
val OnTertiaryContainerLight = Color(0xFF3B1F99)

val BackgroundLight = Color(0xFFF7F7F7)
val SurfaceLight = Color(0xFFFFFFFF)
val SurfaceVariantLight = Color(0xFFF0F0F2)
val SurfaceContainerLowestLight = Color(0xFFFFFFFF)
val SurfaceContainerLowLight = Color(0xFFF5F5F7)
val SurfaceContainerLight = Color(0xFFF0F1F4)
val SurfaceContainerHighLight = Color(0xFFEBECEF)
val SurfaceContainerHighestLight = Color(0xFFE2E3E7)
val OutlineLight = Color(0xFFD1D2D6)
val OutlineVariantLight = Color(0xFFE8E8EC)
val OnBackgroundLight = Color(0xFF19191B)
val OnSurfaceVariantLight = Color(0xFF565963)

// Dark Scheme — Xiaomi HyperOS 2.0 True AMOLED Black + Elevated Neutral Cards + Luminous Xiaomi Blue
val BluePrimaryDark = Color(0xFF5AA0FF)
val XiaomiBlueAccentDark = Color(0xFF3D8BFF)
val BlueSecondaryDark = Color(0xFF82B8FF)
val BlueTertiaryDark = Color(0xFFB4A0FF)

val PrimaryContainerDark = Color(0xFF162C4E)
val OnPrimaryContainerDark = Color(0xFFDCEBFF)
val SecondaryContainerDark = Color(0xFF1B2435)
val OnSecondaryContainerDark = Color(0xFFEBF2FF)
val TertiaryContainerDark = Color(0xFF2D2152)
val OnTertiaryContainerDark = Color(0xFFECE6FF)

val BackgroundDark = Color(0xFF000000)
val SurfaceDark = Color(0xFF19191B)
val SurfaceVariantDark = Color(0xFF242426)
val SurfaceContainerLowestDark = Color(0xFF0A0A0C)
val SurfaceContainerLowDark = Color(0xFF141416)
val SurfaceContainerDark = Color(0xFF1C1C1E)
val SurfaceContainerHighDark = Color(0xFF262629)
val SurfaceContainerHighestDark = Color(0xFF323236)
val OutlineDark = Color(0xFF48484E)
val OutlineVariantDark = Color(0xFF2C2C30)
val OnBackgroundDark = Color(0xFFF2F2F5)
val OnSurfaceVariantDark = Color(0xFFA8AAB2)

// Semantic Colors for Light Theme (HyperOS balanced)
val SuccessLight = Color(0xFF15803D)
val OnSuccessLight = Color(0xFFFFFFFF)
val SuccessContainerLight = Color(0xFFE2F6E9)
val OnSuccessContainerLight = Color(0xFF0E5327)

val WarningLight = Color(0xFFC26408)
val OnWarningLight = Color(0xFFFFFFFF)
val WarningContainerLight = Color(0xFFFFF1DC)
val OnWarningContainerLight = Color(0xFF7A3B00)

val ErrorLight = Color(0xFFD32F2F)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFDE8E8)
val OnErrorContainerLight = Color(0xFF8C1D18)

val InfoLight = Color(0xFF0277BD)
val OnInfoLight = Color(0xFFFFFFFF)
val InfoContainerLight = Color(0xFFE1F2FE)
val OnInfoContainerLight = Color(0xFF0A4A73)

// Semantic Colors for Dark Theme
val SuccessDark = Color(0xFF4ADE80)
val OnSuccessDark = Color(0xFF052E16)
val SuccessContainerDark = Color(0xFF113521)
val OnSuccessContainerDark = Color(0xFFCFF7DD)

val WarningDark = Color(0xFFFFB74D)
val OnWarningDark = Color(0xFF422000)
val WarningContainerDark = Color(0xFF3D260A)
val OnWarningContainerDark = Color(0xFFFFE4BA)

val ErrorDark = Color(0xFFFF6B6B)
val OnErrorDark = Color(0xFF3B0808)
val ErrorContainerDark = Color(0xFF451616)
val OnErrorContainerDark = Color(0xFFFFDAD6)

val InfoDark = Color(0xFF56CCF2)
val OnInfoDark = Color(0xFF062C42)
val InfoContainerDark = Color(0xFF0E3247)
val OnInfoContainerDark = Color(0xFFD4F0FC)

// POS-specific semantic colors (preserved for instant cashier recognition)
val CashColor = Color(0xFF16A34A)
val GCashColor = Color(0xFF007DFE)
val MayaColor = Color(0xFF00B4D8)
val LoadColor = Color(0xFF6D4AFF)
val CreditColor = Color(0xFFD97706)

// Leaderboard, Scanner & Operational Accents
val RankGoldLight = Color(0xFFD97706)
val RankGoldDark = Color(0xFFFBBF24)
val RankSilverLight = Color(0xFF64748B)
val RankSilverDark = Color(0xFF94A3B8)
val RankBronzeLight = Color(0xFFB45309)
val RankBronzeDark = Color(0xFFF59E0B)
val ScannerActiveColor = Color(0xFF00E676)

// Low stock alert colors
val LowStockBadge = Color(0xFFD32F2F)
val ExpiringSoonBadge = Color(0xFFC26408)
val InStockBadge = Color(0xFF15803D)

/**
 * Expanded semantic color roles complementing Miuix [top.yukonga.miuix.kmp.theme.Colors]:
 *  - semantic success / warning / info roles + containers
 *  - fixed accent roles and inverse surfaces
 *  - POS channel accents (GCash, Maya, Load, Credit, scanner, leaderboard)
 */
data class ExpressiveColorRoles(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val primaryFixed: Color,
    val primaryFixedDim: Color,
    val onPrimaryFixed: Color,
    val secondaryFixed: Color,
    val secondaryFixedDim: Color,
    val tertiaryFixed: Color,
    val tertiaryFixedDim: Color,
    val surfaceDim: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val gcash: Color = GCashColor,
    val maya: Color = MayaColor,
    val load: Color = LoadColor,
    val credit: Color = CreditColor,
    val rankGold: Color = RankGoldLight,
    val rankSilver: Color = RankSilverLight,
    val rankBronze: Color = RankBronzeLight,
    val scannerActive: Color = ScannerActiveColor,
)

val LocalExpressiveColors = androidx.compose.runtime.staticCompositionLocalOf {
    ExpressiveRolesLight
}

@Composable
fun expressiveColors(): ExpressiveColorRoles = LocalExpressiveColors.current

val ExpressiveRolesLight = ExpressiveColorRoles(
    success = SuccessLight, onSuccess = OnSuccessLight,
    successContainer = SuccessContainerLight, onSuccessContainer = OnSuccessContainerLight,
    warning = WarningLight, onWarning = OnWarningLight,
    warningContainer = WarningContainerLight, onWarningContainer = OnWarningContainerLight,
    info = InfoLight, onInfo = OnInfoLight,
    infoContainer = InfoContainerLight, onInfoContainer = OnInfoContainerLight,
    primaryFixed = PrimaryContainerLight, primaryFixedDim = BluePrimary,
    onPrimaryFixed = OnPrimaryContainerLight,
    secondaryFixed = SecondaryContainerLight, secondaryFixedDim = BlueSecondary,
    tertiaryFixed = TertiaryContainerLight, tertiaryFixedDim = BlueTertiary,
    surfaceDim = SurfaceContainerHighestLight, inverseSurface = Color(0xFF1C1C1E),
    inverseOnSurface = Color(0xFFF6F6F6),
    rankGold = RankGoldLight, rankSilver = RankSilverLight, rankBronze = RankBronzeLight
)

val ExpressiveRolesDark = ExpressiveColorRoles(
    success = SuccessDark, onSuccess = OnSuccessDark,
    successContainer = SuccessContainerDark, onSuccessContainer = OnSuccessContainerDark,
    warning = WarningDark, onWarning = OnWarningDark,
    warningContainer = WarningContainerDark, onWarningContainer = OnWarningContainerDark,
    info = InfoDark, onInfo = OnInfoDark,
    infoContainer = InfoContainerDark, onInfoContainer = OnInfoContainerDark,
    primaryFixed = Color(0xFF28559A), primaryFixedDim = Color(0xFF1A3A6E),
    onPrimaryFixed = Color(0xFFDCEBFF),
    secondaryFixed = Color(0xFF26344E), secondaryFixedDim = Color(0xFF182234),
    tertiaryFixed = Color(0xFF453480), tertiaryFixedDim = Color(0xFF2C2054),
    surfaceDim = Color(0xFF000000), inverseSurface = Color(0xFFF2F2F5),
    inverseOnSurface = Color(0xFF1C1C1E),
    rankGold = RankGoldDark, rankSilver = RankSilverDark, rankBronze = RankBronzeDark
)
