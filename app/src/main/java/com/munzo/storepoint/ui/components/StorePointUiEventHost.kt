package com.munzo.storepoint.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.StorePointUiEvent
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.UiMessageSeverity
import com.munzo.storepoint.util.PdfExportUtil
import kotlinx.coroutines.launch

private data class SeveritySnackbarVisuals(
    override val message: String,
    val severity: UiMessageSeverity,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = true,
    override val duration: SnackbarDuration = SnackbarDuration.Short
) : SnackbarVisuals

/**
 * Root Material 3 Expressive overlay consuming [StorePointViewModel.uiEvents] and rendering
 * non-overlapping severity-styled snackbars (and system PDF print fallback handoffs).
 */
@Composable
fun StorePointUiEventHost(
    viewModel: StorePointViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is StorePointUiEvent.ShowMessage -> {
                    // Launch so rapid events cancel the previous banner immediately without blocking the collector
                    launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(
                            SeveritySnackbarVisuals(
                                message = event.message,
                                severity = event.severity,
                                duration = if (event.longDuration) SnackbarDuration.Long else SnackbarDuration.Short
                            )
                        )
                    }
                }
                is StorePointUiEvent.OpenSystemPrintFallback -> {
                    PdfExportUtil.exportReceiptPdf(
                        context = context,
                        storeConfig = event.storeConfig,
                        transaction = event.transaction,
                        items = event.items
                    )
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.testTag("storepoint_ui_snackbar_host")
        ) { data ->
            val severity = (data.visuals as? SeveritySnackbarVisuals)?.severity ?: UiMessageSeverity.INFO
            val (containerColor, contentColor, icon) = when (severity) {
                UiMessageSeverity.SUCCESS -> Triple(
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                    Icons.Default.CheckCircle
                )
                UiMessageSeverity.WARNING -> Triple(
                    MaterialTheme.colorScheme.tertiaryContainer,
                    MaterialTheme.colorScheme.onTertiaryContainer,
                    Icons.Default.Warning
                )
                UiMessageSeverity.ERROR -> Triple(
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                    Icons.Default.Error
                )
                UiMessageSeverity.INFO -> Triple(
                    MaterialTheme.colorScheme.inverseSurface,
                    MaterialTheme.colorScheme.inverseOnSurface,
                    Icons.Default.Info
                )
            }

            Snackbar(
                shape = RoundedCornerShape(16.dp),
                containerColor = containerColor,
                contentColor = contentColor
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = contentColor
                    )
                }
            }
        }
    }
}
