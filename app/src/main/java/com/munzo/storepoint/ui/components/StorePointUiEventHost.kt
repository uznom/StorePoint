package com.munzo.storepoint.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.ui.StorePointUiEvent
import com.munzo.storepoint.ui.StorePointViewModel
import com.munzo.storepoint.ui.UiMessageSeverity
import com.munzo.storepoint.ui.theme.ExpressiveMotion
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.PdfExportUtil
import kotlinx.coroutines.launch

private data class SeveritySnackbarVisuals(
    override val message: String,
    val severity: UiMessageSeverity,
    val durationMs: Int = 4000,
    override val actionLabel: String? = null,
    override val withDismissAction: Boolean = true,
    override val duration: SnackbarDuration = SnackbarDuration.Short
) : SnackbarVisuals

/**
 * Root Material 3 Expressive overlay consuming [StorePointViewModel.uiEvents] and rendering
 * top-anchored severity-styled snackbars with spring slide entrance, arrival haptics, and
 * a subtle countdown edge (plus system PDF print fallback handoffs).
 */
@Composable
fun StorePointUiEventHost(
    viewModel: StorePointViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val reduceMotion = LocalReduceMotion.current
    val intensity = LocalMotionIntensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel, tactile) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is StorePointUiEvent.ShowMessage -> {
                    when (event.severity) {
                        UiMessageSeverity.SUCCESS -> tactile.perform(TactileHapticRole.ConfirmSuccess)
                        UiMessageSeverity.WARNING,
                        UiMessageSeverity.ERROR -> tactile.perform(TactileHapticRole.WarningReject)
                        UiMessageSeverity.INFO -> Unit
                    }
                    // Launch so rapid events cancel the previous banner immediately without blocking the collector
                    launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        val duration = if (event.longDuration) SnackbarDuration.Long else SnackbarDuration.Short
                        val durationMs = if (event.longDuration) 9000 else 3800
                        snackbarHostState.showSnackbar(
                            SeveritySnackbarVisuals(
                                message = event.message,
                                severity = event.severity,
                                durationMs = durationMs,
                                duration = duration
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
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.testTag("storepoint_ui_snackbar_host")
        ) { data ->
            AnimatedContent(
                targetState = data,
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        (slideInVertically(animationSpec = ExpressiveMotion.fastSpatial(intensity)) { -it } +
                            scaleIn(initialScale = 0.94f, animationSpec = ExpressiveMotion.defaultSpatial(intensity)) +
                            fadeIn(animationSpec = ExpressiveMotion.fastEffects())) togetherWith
                            (slideOutVertically(animationSpec = ExpressiveMotion.fastEffects()) { -it / 2 } +
                                fadeOut(animationSpec = ExpressiveMotion.fastEffects()))
                    }
                },
                label = "uiEventBanner"
            ) { currentData ->
                val visuals = currentData.visuals as? SeveritySnackbarVisuals
                val severity = visuals?.severity ?: UiMessageSeverity.INFO
                val durationMs = visuals?.durationMs ?: 3800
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

                val progress = remember(currentData) { Animatable(1f) }
                LaunchedEffect(currentData, reduceMotion) {
                    if (!reduceMotion) {
                        progress.snapTo(1f)
                        progress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                        )
                    }
                }

                Snackbar(
                    shape = RoundedCornerShape(18.dp),
                    containerColor = containerColor,
                    contentColor = contentColor
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                text = currentData.visuals.message,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = contentColor
                            )
                        }
                        if (!reduceMotion) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(contentColor.copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                                        .height(2.5.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(contentColor.copy(alpha = 0.65f))
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
