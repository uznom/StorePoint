package com.munzo.storepoint.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroCard
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroDivider
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HyperOsCardDefaults
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.expressiveCard
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

/**
 * Tab 3: Quick Share Hub for StorePoint App-Only Transfer
 */
@Composable
fun InventoryQuickShareHubTab(
    viewModel: StorePointViewModel,
    totalProducts: Int,
    totalCategories: Int
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HeroCard(
            modifier = Modifier
                .fillMaxWidth()
                .expressiveCard(cornerRadius = 24.dp),
            shape = HyperOsSquircleShape(24.dp),
            colors = HyperOsCardDefaults.cardColors(
                containerColor = HyperOsTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = HyperOsTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = HyperOsTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = "App-Only Quick Share",
                    style = HyperOsTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = HyperOsTheme.colorScheme.onSurface
                )

                Text(
                    text = "Export and beam store inventory data directly between Android devices running StorePoint. The file is packaged as an app-only .spinventory container for secure terminal-to-terminal sync.",
                    style = HyperOsTheme.typography.bodyMedium,
                    color = HyperOsTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                HeroDivider(modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Products",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.outline
                        )
                        Text(
                            "$totalProducts",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Categories",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.outline
                        )
                        Text(
                            "$totalCategories",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "Format",
                            style = HyperOsTheme.typography.labelSmall,
                            color = HyperOsTheme.colorScheme.outline
                        )
                        Text(
                            ".spinventory",
                            style = HyperOsTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = HyperOsTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                HeroButton(
                    onClick = { viewModel.shareInventoryViaQuickShare(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_quick_share_button"),
                    text = "Share Inventory via Quick Share",
                    icon = Icons.Default.Share,
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Lg
                )

                Spacer(modifier = Modifier.height(8.dp))

                HeroButton(
                    onClick = { viewModel.shareStockSheetCsv(context) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hub_share_stock_sheet_csv_button"),
                    text = "Export Stock Sheet (CSV / Excel)",
                    icon = Icons.Default.Description,
                    color = HeroColor.Default,
                    variant = HeroButtonVariant.Bordered,
                    size = HeroSize.Lg
                )
            }
        }

        HeroCard(
            modifier = Modifier.fillMaxWidth(),
            colors = HyperOsCardDefaults.cardColors(
                containerColor = HyperOsTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            shape = HyperOsSquircleShape(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    tint = HyperOsTheme.colorScheme.secondary
                )
                Column {
                    Text(
                        "Admin Import Control",
                        fontWeight = FontWeight.Bold,
                        style = HyperOsTheme.typography.labelLarge,
                        color = HyperOsTheme.colorScheme.onSurface
                    )
                    Text(
                        "On the receiving terminal, this data is imported under Admin Center → Security → Import Inventory Data, certified by Admin 4-digit PIN.",
                        style = HyperOsTheme.typography.bodySmall,
                        color = HyperOsTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}
