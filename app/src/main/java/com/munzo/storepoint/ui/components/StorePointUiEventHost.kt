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
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.LocalMotionIntensity
import com.munzo.storepoint.ui.theme.LocalReduceMotion
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.expressiveColors
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.PdfExportUtil
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

private data class HyperOsToastState(
    val id: Long,
    val message: String,
    val severity: UiMessageSeverity,
    val durationMs: Long
)

/**
 * Root HyperOS toast/banner overlay consuming [StorePointViewModel.uiEvents] without Material 3 Snackbar.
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
    var activeToast by remember { mutableStateOf<HyperOsToastState?>(null) }

    LaunchedEffect(viewModel, tactile) {
        var counter = 0L
        viewModel.uiEvents.collect { event ->
            when (event) {
                is StorePointUiEvent.ShowMessage -> {
                    when (event.severity) {
                        UiMessageSeverity.SUCCESS -> tactile.perform(TactileHapticRole.ConfirmSuccess)
                        UiMessageSeverity.WARNING,
                        UiMessageSeverity.ERROR -> tactile.perform(TactileHapticRole.WarningReject)
                        UiMessageSeverity.INFO -> Unit
                    }
                    counter += 1L
                    activeToast = HyperOsToastState(
                        id = counter,
                        message = event.message,
                        severity = event.severity,
                        durationMs = if (event.longDuration) 9000L else 3800L
                    )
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

    LaunchedEffect(activeToast?.id) {
        val current = activeToast ?: return@LaunchedEffect
        delay(current.durationMs)
        if (activeToast?.id == current.id) activeToast = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("storepoint_ui_snackbar_host"),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedContent(
            targetState = activeToast,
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
        ) { toast ->
            if (toast != null) {
                val roles = expressiveColors()
                val (containerColor, contentColor, icon) = when (toast.severity) {
                    UiMessageSeverity.SUCCESS -> Triple(roles.successContainer, roles.onSuccessContainer, Icons.Default.CheckCircle)
                    UiMessageSeverity.WARNING -> Triple(roles.warningContainer, roles.onWarningContainer, Icons.Default.Warning)
                    UiMessageSeverity.ERROR -> Triple(HyperOsTheme.colorScheme.errorContainer, HyperOsTheme.colorScheme.onErrorContainer, Icons.Default.Error)
                    UiMessageSeverity.INFO -> Triple(HyperOsTheme.colorScheme.inverseSurface, HyperOsTheme.colorScheme.inverseOnSurface, Icons.Default.Info)
                }

                val progress = remember(toast.id) { Animatable(1f) }
                LaunchedEffect(toast.id, reduceMotion) {
                    if (!reduceMotion) {
                        progress.snapTo(1f)
                        progress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = toast.durationMs.toInt(), easing = LinearEasing)
                        )
                    }
                }

                Surface(
                    shape = HyperOsSquircleShape(18.dp),
                    color = containerColor,
                    contentColor = contentColor,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .clickable { activeToast = null }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
                            Text(
                                text = toast.message,
                                style = HyperOsTheme.typography.bodyMedium,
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
