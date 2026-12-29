package com.munzo.storepoint.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.components.HeroCardHeader
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.theme.ExpressiveLargeIncreasedShape
import com.munzo.storepoint.ui.theme.HeroUITheme
import com.munzo.storepoint.ui.theme.tabular
import com.munzo.storepoint.util.DatabaseBackupManager
import java.io.File

/**
 * Stage 1 of Initial Setup: Store Identity & Live Receipt Header Preview.
 */
@Composable
fun SetupStageStorePanel(
    context: Context,
    viewModel: StorePointViewModel,
    formData: SetupFormData,
    onUpdate: (SetupFormData) -> Unit,
    existingBackupFile: File?,
    existingBackupMeta: DatabaseBackupManager.BackupMetadata?,
    showRestoreDismissed: Boolean,
    onDismissRestore: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        HeroCardHeader(
            title = stringResource(R.string.setup_stage1_title),
            subtitle = stringResource(R.string.setup_stage1_subtitle),
            icon = Icons.Default.Store,
            iconColor = MaterialTheme.colorScheme.primary
        )

        if (existingBackupMeta != null && !showRestoreDismissed) {
            SetupExistingBackupBanner(
                context = context,
                viewModel = viewModel,
                existingBackupMeta = existingBackupMeta,
                existingBackupFile = existingBackupFile,
                onDismiss = onDismissRestore
            )
        }

        HeroInput(
            value = formData.storeName,
            onValueChange = { onUpdate(formData.copy(storeName = it)) },
            label = { Text(stringResource(R.string.setup_store_name_label)) },
            placeholder = { Text(stringResource(R.string.setup_store_name_placeholder)) },
            supportingText = { Text(stringResource(R.string.setup_store_name_helper)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Store,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("store_name_input"),
            singleLine = true,
            shape = HeroUITheme.radius.md
        )

        // Live miniature customer receipt preview card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = ExpressiveLargeIncreasedShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.setup_receipt_preview_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Text(
                    text = formData.storeName.trim().ifEmpty { stringResource(R.string.setup_store_name_placeholder) },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "OFFICIAL RETAIL RECEIPT · TERMINAL #01",
                    style = MaterialTheme.typography.labelSmall.tabular,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Sample Item × 1",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${formData.currencySymbol}100.00",
                        style = MaterialTheme.typography.bodySmall.tabular,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
