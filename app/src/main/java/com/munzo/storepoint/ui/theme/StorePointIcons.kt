package com.munzo.storepoint.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Activity
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.BadgeCheck
import com.composables.icons.lucide.Banknote
import com.composables.icons.lucide.Barcode
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Box as LucideBox
import com.composables.icons.lucide.Calculator
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.ChartColumn
import com.composables.icons.lucide.ChartColumnIncreasing
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.CircleDot
import com.composables.icons.lucide.CirclePlus
import com.composables.icons.lucide.CircleX
import com.composables.icons.lucide.ClipboardCheck
import com.composables.icons.lucide.ClipboardList
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.ClockAlert
import com.composables.icons.lucide.Coins
import com.composables.icons.lucide.CreditCard
import com.composables.icons.lucide.CupSoda
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Ellipsis
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.Eraser
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Factory
import com.composables.icons.lucide.FileDown
import com.composables.icons.lucide.FileSpreadsheet
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.FingerprintPattern
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.KeyRound
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.LayoutDashboard
import com.composables.icons.lucide.LayoutGrid
import com.composables.icons.lucide.List
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.LockKeyhole
import com.composables.icons.lucide.LockOpen
import com.composables.icons.lucide.LogIn
import com.composables.icons.lucide.LogOut
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Package
import com.composables.icons.lucide.PackageCheck
import com.composables.icons.lucide.PackagePlus
import com.composables.icons.lucide.PackageSearch
import com.composables.icons.lucide.PanelLeftClose
import com.composables.icons.lucide.PanelLeftOpen
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Percent
import com.composables.icons.lucide.Phone
import com.composables.icons.lucide.Pill
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Printer
import com.composables.icons.lucide.QrCode
import com.composables.icons.lucide.Receipt
import com.composables.icons.lucide.ReceiptText
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Save
import com.composables.icons.lucide.Scan
import com.composables.icons.lucide.ScanBarcode
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Send
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.ShieldAlert
import com.composables.icons.lucide.ShieldCheck
import com.composables.icons.lucide.Shirt
import com.composables.icons.lucide.ShoppingBag
import com.composables.icons.lucide.ShoppingBasket
import com.composables.icons.lucide.ShoppingCart
import com.composables.icons.lucide.Smartphone
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.SquarePen
import com.composables.icons.lucide.Store
import com.composables.icons.lucide.Tag
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.TrendingUp
import com.composables.icons.lucide.TriangleAlert
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.Upload
import com.composables.icons.lucide.User
import com.composables.icons.lucide.UserCheck
import com.composables.icons.lucide.UserCog
import com.composables.icons.lucide.UserPlus
import com.composables.icons.lucide.UserRound
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Utensils
import com.composables.icons.lucide.Wallet
import com.composables.icons.lucide.Wrench
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Zap
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface

/**
 * Unified Lucide 2px geometric stroke iconography for StorePoint's HyperOS 2.0 design system.
 * Pairs seamlessly with DM Sans / Onest typography and borderless Miuix squircle surfaces.
 */
object StorePointIcons {
    // Navigation & Chrome
    val Menu: ImageVector = Lucide.Menu
    val PanelClose: ImageVector = Lucide.PanelLeftClose
    val PanelOpen: ImageVector = Lucide.PanelLeftOpen
    val ArrowLeft: ImageVector = Lucide.ArrowLeft
    val ArrowRight: ImageVector = Lucide.ArrowRight
    val ChevronLeft: ImageVector = Lucide.ChevronLeft
    val ChevronRight: ImageVector = Lucide.ChevronRight
    val ChevronDown: ImageVector = Lucide.ChevronDown
    val MoreVertical: ImageVector = Lucide.EllipsisVertical
    val MoreHorizontal: ImageVector = Lucide.Ellipsis
    val Close: ImageVector = Lucide.X
    val ExternalLink: ImageVector = Lucide.ExternalLink

    // Search & Scanning
    val Search: ImageVector = Lucide.Search
    val ScanBarcode: ImageVector = Lucide.ScanBarcode
    val Scan: ImageVector = Lucide.Scan
    val QrCode: ImageVector = Lucide.QrCode
    val Barcode: ImageVector = Lucide.Barcode

    // Actions
    val Plus: ImageVector = Lucide.Plus
    val CirclePlus: ImageVector = Lucide.CirclePlus
    val Minus: ImageVector = Lucide.Minus
    val Check: ImageVector = Lucide.Check
    val Edit: ImageVector = Lucide.Pencil
    val SquarePen: ImageVector = Lucide.SquarePen
    val Delete: ImageVector = Lucide.Trash2
    val Eraser: ImageVector = Lucide.Eraser
    val Pause: ImageVector = Lucide.Pause
    val Save: ImageVector = Lucide.Save
    val Send: ImageVector = Lucide.Send
    val Refresh: ImageVector = Lucide.RefreshCw
    val Share: ImageVector = Lucide.Share2
    val Download: ImageVector = Lucide.Download
    val Upload: ImageVector = Lucide.Upload
    val FileDown: ImageVector = Lucide.FileDown
    val FileText: ImageVector = Lucide.FileText
    val FileSpreadsheet: ImageVector = Lucide.FileSpreadsheet
    val Print: ImageVector = Lucide.Printer
    val Phone: ImageVector = Lucide.Phone

    // POS, Cart & Payments
    val Cart: ImageVector = Lucide.ShoppingCart
    val Bag: ImageVector = Lucide.ShoppingBag
    val Basket: ImageVector = Lucide.ShoppingBasket
    val Store: ImageVector = Lucide.Store
    val Smartphone: ImageVector = Lucide.Smartphone
    val Calculator: ImageVector = Lucide.Calculator
    val CreditCard: ImageVector = Lucide.CreditCard
    val Banknote: ImageVector = Lucide.Banknote
    val Wallet: ImageVector = Lucide.Wallet
    val Coins: ImageVector = Lucide.Coins
    val Receipt: ImageVector = Lucide.Receipt
    val ReceiptText: ImageVector = Lucide.ReceiptText
    val Percent: ImageVector = Lucide.Percent
    val Tag: ImageVector = Lucide.Tag
    val Zap: ImageVector = Lucide.Zap
    val ReturnOrder: ImageVector = Lucide.RefreshCw

    // Admin & Analytics
    val Dashboard: ImageVector = Lucide.LayoutDashboard
    val Grid: ImageVector = Lucide.LayoutGrid
    val List: ImageVector = Lucide.List
    val ChartColumn: ImageVector = Lucide.ChartColumn
    val ChartIncreasing: ImageVector = Lucide.ChartColumnIncreasing
    val TrendingUp: ImageVector = Lucide.TrendingUp
    val Activity: ImageVector = Lucide.Activity
    val History: ImageVector = Lucide.History
    val BookOpen: ImageVector = Lucide.BookOpen
    val Calendar: ImageVector = Lucide.Calendar
    val CalendarClock: ImageVector = Lucide.CalendarClock
    val Clock: ImageVector = Lucide.Clock
    val ClockAlert: ImageVector = Lucide.ClockAlert
    val ClipboardCheck: ImageVector = Lucide.ClipboardCheck
    val ClipboardList: ImageVector = Lucide.ClipboardList
    val Settings: ImageVector = Lucide.Settings
    val Layers: ImageVector = Lucide.Layers

    // Inventory & Supply Chain
    val Package: ImageVector = Lucide.Package
    val PackagePlus: ImageVector = Lucide.PackagePlus
    val PackageCheck: ImageVector = Lucide.PackageCheck
    val PackageSearch: ImageVector = Lucide.PackageSearch
    val Box: ImageVector = Lucide.LucideBox
    val Truck: ImageVector = Lucide.Truck
    val Factory: ImageVector = Lucide.Factory

    // Status & Alerts
    val Info: ImageVector = Lucide.Info
    val Success: ImageVector = Lucide.CircleCheck
    val Warning: ImageVector = Lucide.TriangleAlert
    val Error: ImageVector = Lucide.CircleAlert
    val CircleX: ImageVector = Lucide.CircleX
    val CircleDot: ImageVector = Lucide.CircleDot
    val Verified: ImageVector = Lucide.BadgeCheck
    val Sparkles: ImageVector = Lucide.Sparkles

    // Staff, Security & Auth
    val User: ImageVector = Lucide.User
    val UserRound: ImageVector = Lucide.UserRound
    val Users: ImageVector = Lucide.Users
    val UserPlus: ImageVector = Lucide.UserPlus
    val UserCog: ImageVector = Lucide.UserCog
    val UserCheck: ImageVector = Lucide.UserCheck
    val Shield: ImageVector = Lucide.Shield
    val ShieldCheck: ImageVector = Lucide.ShieldCheck
    val ShieldAlert: ImageVector = Lucide.ShieldAlert
    val Lock: ImageVector = Lucide.Lock
    val LockKeyhole: ImageVector = Lucide.LockKeyhole
    val LockOpen: ImageVector = Lucide.LockOpen
    val KeyRound: ImageVector = Lucide.KeyRound
    val Fingerprint: ImageVector = Lucide.FingerprintPattern
    val LogIn: ImageVector = Lucide.LogIn
    val LogOut: ImageVector = Lucide.LogOut
    val Database: ImageVector = Lucide.Database

    // Categories
    val Food: ImageVector = Lucide.Utensils
    val Drink: ImageVector = Lucide.CupSoda
    val Apparel: ImageVector = Lucide.Shirt
    val Pharma: ImageVector = Lucide.Pill
    val Tools: ImageVector = Lucide.Wrench
}

/**
 * Curated HyperOS 2.0 Settings-style soft squircle badge color pairs.
 * Automatically adapts between airy pastel light surfaces and deep obsidian dark tints.
 */
enum class HyperOsBadgeTone {
    Blue,
    Emerald,
    Amber,
    Coral,
    Indigo,
    Teal,
    Violet,
    Slate
}

@Composable
fun hyperOsBadgeColors(tone: HyperOsBadgeTone): Pair<Color, Color> {
    val isLight = HyperOsTheme.colorScheme.background.luminance() > 0.45f
    return when (tone) {
        HyperOsBadgeTone.Blue -> if (isLight) Color(0xFFE8F1FE) to Color(0xFF145ED6) else Color(0xFF142847) to Color(0xFF60A5FA)
        HyperOsBadgeTone.Emerald -> if (isLight) Color(0xFFE6F7EF) to Color(0xFF0A8754) else Color(0xFF112E22) to Color(0xFF34D399)
        HyperOsBadgeTone.Amber -> if (isLight) Color(0xFFFFF4E0) to Color(0xFFC26D00) else Color(0xFF33240C) to Color(0xFFFBBF24)
        HyperOsBadgeTone.Coral -> if (isLight) Color(0xFFFEECEB) to Color(0xFFD63B30) else Color(0xFF3B1816) to Color(0xFFF87171)
        HyperOsBadgeTone.Indigo -> if (isLight) Color(0xFFECEEFE) to Color(0xFF3F51B5) else Color(0xFF1E2246) to Color(0xFF818CF8)
        HyperOsBadgeTone.Teal -> if (isLight) Color(0xFFE6F6F5) to Color(0xFF007D77) else Color(0xFF0E2D2C) to Color(0xFF2DD4BF)
        HyperOsBadgeTone.Violet -> if (isLight) Color(0xFFF2EDFE) to Color(0xFF6D3CE0) else Color(0xFF261942) to Color(0xFFA78BFA)
        HyperOsBadgeTone.Slate -> if (isLight) Color(0xFFEEF0F4) to Color(0xFF475569) else Color(0xFF23262C) to Color(0xFF94A3B8)
    }
}

/**
 * Signature Xiaomi HyperOS 2.0 Settings-style squircle icon badge with crisp Lucide stroke icon.
 */
@Composable
fun HyperOsIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: HyperOsBadgeTone = HyperOsBadgeTone.Blue,
    containerColor: Color? = null,
    tint: Color? = null,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    cornerRadius: Dp = 11.dp,
    contentDescription: String? = null
) {
    val (defaultBg, defaultFg) = hyperOsBadgeColors(tone)
    Surface(
        shape = HyperOsSquircleShape(cornerRadius),
        color = containerColor ?: defaultBg,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint ?: defaultFg,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
