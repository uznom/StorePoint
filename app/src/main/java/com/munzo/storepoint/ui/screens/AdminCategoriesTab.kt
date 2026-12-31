package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.ui.components.ExpressiveEmptyState
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.theme.BluePrimary
import com.munzo.storepoint.ui.theme.ExpressiveType
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.StorePointIcons
import com.munzo.storepoint.ui.theme.hyperOsOverscrollVertical
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

val CATEGORY_COLOR_PRESETS = listOf(
    "#10B981" to "Emerald",
    "#2563EB" to "Royal Blue",
    "#F59E0B" to "Amber",
    "#8B5CF6" to "Purple",
    "#EF4444" to "Crimson",
    "#14B8A6" to "Teal",
    "#EC4899" to "Pink",
    "#64748B" to "Slate"
)

val CATEGORY_ICON_PRESETS = listOf(
    "folder" to "Folder",
    "restaurant" to "Food",
    "local_drink" to "Drinks",
    "devices" to "Gadgets",
    "checkroom" to "Apparel",
    "shopping_bag" to "Goods",
    "medication" to "Pharma",
    "cleaning_services" to "Cleaning"
)

fun getCategoryIconVector(iconBadge: String): ImageVector {
    return when (iconBadge.lowercase()) {
        "restaurant", "food" -> StorePointIcons.Food
        "local_drink", "drink", "beverage" -> StorePointIcons.Drink
        "devices", "electronic", "gadget" -> StorePointIcons.Smartphone
        "checkroom", "apparel", "clothing" -> StorePointIcons.Apparel
        "shopping_bag", "bag", "goods" -> StorePointIcons.Bag
        "medication", "medicine", "pharma" -> StorePointIcons.Pharma
        "cleaning_services", "cleaning" -> StorePointIcons.Sparkles
        "inventory", "stock" -> StorePointIcons.Package
        else -> StorePointIcons.Layers
    }
}

fun parseCategoryColor(hex: String, fallback: Color = BluePrimary): Color {
    if (hex.isBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun CategoriesTab(
    categories: List<Category>,
    onDelete: (Int) -> Unit,
    onAddClick: () -> Unit,
    onEditClick: (Category) -> Unit = {}
) {
    val colorScheme = HyperOsTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Product Categories",
                style = ExpressiveType.titleLarge,
                color = colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HeroButton(
                onClick = onAddClick,
                modifier = Modifier.testTag("add_category_button"),
                text = "New Category",
                icon = StorePointIcons.Plus,
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Md
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .hyperOsOverscrollVertical(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (categories.isEmpty()) {
                item {
                    ExpressiveEmptyState(
                        icon = StorePointIcons.Layers,
                        title = "No Categories Yet",
                        subtitle = "Create categories to organize your catalog and speed up checkout browsing.",
                        action = {
                            HeroButton(
                                onClick = onAddClick,
                                text = "New Category",
                                icon = StorePointIcons.Plus,
                                color = HeroColor.Primary,
                                variant = HeroButtonVariant.Solid,
                                size = HeroSize.Md
                            )
                        }
                    )
                }
            } else {
                items(categories) { item ->
                    val accentColor = parseCategoryColor(item.colorAccent, colorScheme.primary)
                    val iconVector = getCategoryIconVector(item.iconBadge)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = HyperOsSquircleShape(20.dp),
                        color = colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = HyperOsSquircleShape(12.dp),
                                    color = accentColor.copy(alpha = 0.14f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = iconVector,
                                            contentDescription = item.name,
                                            tint = accentColor,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.name,
                                        style = ExpressiveType.titleMedium,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (item.colorAccent.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(accentColor, CircleShape)
                                            )
                                            Text(
                                                item.colorAccent,
                                                style = HyperOsTheme.typography.labelSmall,
                                                color = colorScheme.outline
                                            )
                                        }
                                        if (item.iconBadge.isNotBlank()) {
                                            Text(
                                                "• ${item.iconBadge}",
                                                style = HyperOsTheme.typography.labelSmall,
                                                color = colorScheme.outline
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = { onEditClick(item) },
                                    modifier = Modifier
                                        .minTouchTarget()
                                        .testTag("edit_category_${item.id}")
                                ) {
                                    Icon(
                                        StorePointIcons.Edit,
                                        contentDescription = "Edit category",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Surface(
                                    onClick = { onDelete(item.id) },
                                    shape = CircleShape,
                                    color = colorScheme.errorContainer.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .minTouchTarget()
                                        .testTag("delete_category_${item.id}")
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            StorePointIcons.Delete,
                                            contentDescription = "Delete category",
                                            tint = colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
