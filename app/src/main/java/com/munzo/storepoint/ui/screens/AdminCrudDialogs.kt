package com.munzo.storepoint.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.munzo.storepoint.data.Category
import com.munzo.storepoint.data.User
import com.munzo.storepoint.ui.BarcodeScannerDialog
import com.munzo.storepoint.ui.components.ExpressiveAlertDialog
import com.munzo.storepoint.ui.components.ExpressiveButton
import com.munzo.storepoint.ui.components.ExpressiveButtonSize
import com.munzo.storepoint.ui.components.ExpressiveButtonVariant
import com.munzo.storepoint.ui.components.HeroButton
import com.munzo.storepoint.ui.components.HeroButtonVariant
import com.munzo.storepoint.ui.components.HeroChip
import com.munzo.storepoint.ui.components.HeroChipVariant
import com.munzo.storepoint.ui.components.HeroColor
import com.munzo.storepoint.ui.components.HeroFilterChip
import com.munzo.storepoint.ui.components.HeroInput
import com.munzo.storepoint.ui.components.HeroSize
import com.munzo.storepoint.ui.components.HeroTextButton
import com.munzo.storepoint.ui.components.minTouchTarget
import com.munzo.storepoint.ui.layout.LocalAdaptiveMetrics
import com.munzo.storepoint.ui.theme.ExpressiveOtpPinInput
import com.munzo.storepoint.ui.theme.HyperOsSquircleShape
import com.munzo.storepoint.ui.theme.HyperOsTheme
import com.munzo.storepoint.ui.theme.TactileHapticRole
import com.munzo.storepoint.ui.theme.hyperOsOverscrollHorizontal
import com.munzo.storepoint.ui.theme.rememberTactileFeedback
import com.munzo.storepoint.util.ScannerAudioHelper
import com.munzo.storepoint.util.SecurityHelper
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text

@Composable
internal fun AdminDeleteConfirmDialog(
    targetName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val colorScheme = HyperOsTheme.colorScheme

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Confirm Deletion", color = colorScheme.onSurface) },
        text = {
            Text(
                text = "Are you absolutely sure you want to delete '$targetName'? This choice is permanent and cannot be undone.",
                color = colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            ExpressiveButton(
                onClick = {
                    tactile.perform(TactileHapticRole.WarningReject)
                    onConfirm()
                },
                label = "Delete",
                variant = ExpressiveButtonVariant.FILLED,
                size = ExpressiveButtonSize.M,
                containerColor = colorScheme.error,
                contentColor = colorScheme.onError
            )
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, text = "Cancel")
        }
    )
}

@Composable
internal fun AdminCategoryCrudDialog(
    editingCategory: Category?,
    onSave: (Category) -> Unit,
    onDismiss: () -> Unit
) {
    val tactile = rememberTactileFeedback()
    val colorScheme = HyperOsTheme.colorScheme
    var categoryNameInput by remember(editingCategory) { mutableStateOf(editingCategory?.name ?: "") }
    var selectedColor by remember(editingCategory) {
        mutableStateOf(editingCategory?.colorAccent?.ifBlank { "#2563EB" } ?: "#2563EB")
    }
    var selectedIcon by remember(editingCategory) {
        mutableStateOf(editingCategory?.iconBadge?.ifBlank { "folder" } ?: "folder")
    }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        confirmButton = {
            HeroButton(
                onClick = {
                    if (categoryNameInput.isNotBlank()) {
                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                        onSave(
                            Category(
                                id = editingCategory?.id ?: 0,
                                name = categoryNameInput.trim(),
                                colorAccent = selectedColor,
                                iconBadge = selectedIcon
                            )
                        )
                    } else {
                        tactile.perform(TactileHapticRole.WarningReject)
                    }
                },
                modifier = Modifier.testTag("category_submit"),
                text = "Save Category",
                color = HeroColor.Primary,
                variant = HeroButtonVariant.Solid,
                size = HeroSize.Md
            )
        },
        dismissButton = {
            HeroTextButton(onClick = onDismiss, text = "Cancel")
        },
        title = {
            Text(
                if (editingCategory == null) "Add Category Folder" else "Edit Category Details",
                color = colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                HeroInput(
                    value = categoryNameInput,
                    onValueChange = { categoryNameInput = it },
                    label = { Text("Category Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category_name_input"),
                    singleLine = true
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Color Accent:", style = HyperOsTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperOsOverscrollHorizontal()
                            .horizontalScroll(rememberScrollState())
                            .testTag("category_color_picker"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CATEGORY_COLOR_PRESETS.forEach { (hex, label) ->
                            val isSelected = selectedColor.equals(hex, ignoreCase = true)
                            val chipColor = parseCategoryColor(hex)
                            Surface(
                                onClick = {
                                    tactile.perform(TactileHapticRole.Tap)
                                    selectedColor = hex
                                },
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .minTouchTarget()
                                    .testTag("category_color_chip_$hex")
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(chipColor, CircleShape)
                                            .then(
                                                if (isSelected) Modifier.border(2.5.dp, colorScheme.onSurface, CircleShape)
                                                else Modifier
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = label,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Icon Badge:", style = HyperOsTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperOsOverscrollHorizontal()
                            .horizontalScroll(rememberScrollState())
                            .testTag("category_icon_picker"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CATEGORY_ICON_PRESETS.forEach { (iconKey, label) ->
                            HeroFilterChip(
                                selected = selectedIcon.equals(iconKey, ignoreCase = true),
                                onClick = { selectedIcon = iconKey },
                                icon = getCategoryIconVector(iconKey),
                                label = label,
                                modifier = Modifier.testTag("category_icon_chip_$iconKey")
                            )
                        }
                    }
                }

                val previewColor = parseCategoryColor(selectedColor, colorScheme.primary)
                val previewIcon = getCategoryIconVector(selectedIcon)
                Surface(
                    shape = HyperOsSquircleShape(12.dp),
                    color = previewColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, previewColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = HyperOsSquircleShape(8.dp),
                            color = previewColor,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = previewIcon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (categoryNameInput.isBlank()) "Category Preview" else categoryNameInput,
                                fontWeight = FontWeight.Bold,
                                style = HyperOsTheme.typography.bodyMedium,
                                color = colorScheme.onSurface
                            )
                            Text(
                                text = "Color: $selectedColor • Icon: $selectedIcon",
                                style = HyperOsTheme.typography.labelSmall,
                                color = colorScheme.outline
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
internal fun AdminUserCrudDialog(
    editingUser: User?,
    onSave: (User) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tactile = rememberTactileFeedback()
    val colorScheme = HyperOsTheme.colorScheme
    var inputUsername by remember(editingUser) { mutableStateOf(editingUser?.username ?: "") }
    var inputPin by remember(editingUser) { mutableStateOf("") }
    var inputBarcodeId by remember(editingUser) { mutableStateOf(editingUser?.barcodeId ?: "") }
    var inputRole by remember(editingUser) { mutableStateOf(editingUser?.role ?: "CASHIER") }
    var showStaffCameraScanner by remember { mutableStateOf(false) }

    ExpressiveAlertDialog(
        onDismissRequest = onDismiss,
        adaptiveSheetOnCompact = true,
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroButton(
                    onClick = {
                        val pinToSave = if (inputPin.isNotEmpty()) inputPin else (editingUser?.pinHash ?: "")
                        if (inputUsername.isBlank()) {
                            tactile.perform(TactileHapticRole.WarningReject)
                            Toast.makeText(context, "Username cannot be empty.", Toast.LENGTH_SHORT).show()
                            return@HeroButton
                        }
                        if (editingUser == null && !SecurityHelper.isValidPin(inputPin)) {
                            tactile.perform(TactileHapticRole.WarningReject)
                            Toast.makeText(
                                context,
                                "A full ${SecurityHelper.PIN_LENGTH}-digit security PIN is required.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@HeroButton
                        }
                        if (inputPin.isNotEmpty() && !SecurityHelper.isValidPin(inputPin)) {
                            tactile.perform(TactileHapticRole.WarningReject)
                            Toast.makeText(
                                context,
                                "PIN must be exactly ${SecurityHelper.PIN_LENGTH} digits.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@HeroButton
                        }
                        if (inputPin.isNotEmpty() && SecurityHelper.isWeakPin(inputPin)) {
                            tactile.perform(TactileHapticRole.WarningReject)
                            Toast.makeText(
                                context,
                                "That PIN is too easy to guess. ${SecurityHelper.pinPolicyHint()}",
                                Toast.LENGTH_LONG
                            ).show()
                            return@HeroButton
                        }

                        val toSave = User(
                            username = inputUsername.trim(),
                            pinHash = if (inputPin.isNotEmpty()) SecurityHelper.hashPin(inputPin) else pinToSave,
                            role = inputRole,
                            barcodeId = inputBarcodeId.trim(),
                            biometricEnrolled = editingUser?.biometricEnrolled ?: false,
                            pinResetRequired = false
                        )
                        tactile.perform(TactileHapticRole.ConfirmSuccess)
                        onSave(toSave)
                        if (inputRole == "INVENTORY") {
                            Toast.makeText(
                                context,
                                "Inventory audit account successfully registered & certified!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("user_submit"),
                    text = if (editingUser != null) "Save Changes" else "Add Staff User",
                    icon = if (editingUser != null) Icons.Default.Save else Icons.Default.PersonAdd,
                    color = HeroColor.Primary,
                    variant = HeroButtonVariant.Solid,
                    size = HeroSize.Md
                )

                HeroButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().testTag("user_cancel"),
                    text = "Cancel",
                    icon = Icons.Default.Close,
                    color = HeroColor.Default,
                    variant = HeroButtonVariant.Light,
                    size = HeroSize.Md
                )
            }
        },
        dismissButton = null,
        title = {
            Text(
                text = if (editingUser != null) "Edit Staff Account" else "Add Local Staff Account",
                style = HyperOsTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroInput(
                    value = inputUsername,
                    onValueChange = { inputUsername = it },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth().testTag("staff_username_input"),
                    singleLine = true,
                    enabled = editingUser == null
                )

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (editingUser != null) {
                            "New ${SecurityHelper.PIN_LENGTH}-Digit PIN (Leave blank to keep)"
                        } else {
                            "${SecurityHelper.PIN_LENGTH}-Digit Security PIN"
                        },
                        style = HyperOsTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val pinIsWeak = inputPin.isNotEmpty() && SecurityHelper.isWeakPin(inputPin)
                    ExpressiveOtpPinInput(
                        pin = inputPin,
                        onPinChange = { inputPin = it },
                        isMasked = true,
                        isError = pinIsWeak,
                        modifier = Modifier.fillMaxWidth().testTag("staff_password_input")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            pinIsWeak -> "Too easy to guess — ${SecurityHelper.pinPolicyHint()}"
                            inputPin.length == SecurityHelper.PIN_LENGTH -> "✓ PIN ready"
                            else -> "${inputPin.length}/${SecurityHelper.PIN_LENGTH} digits"
                        },
                        style = HyperOsTheme.typography.labelSmall,
                        color = when {
                            pinIsWeak -> colorScheme.error
                            inputPin.length == SecurityHelper.PIN_LENGTH -> colorScheme.primary
                            else -> colorScheme.outline
                        }
                    )
                }

                val isTablet = !LocalAdaptiveMetrics.current.isCompactWidth
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroInput(
                        value = inputBarcodeId,
                        onValueChange = { inputBarcodeId = it },
                        label = { Text("Staff Badge Barcode ID") },
                        placeholder = { Text("e.g. EMP_ID_789") },
                        modifier = Modifier.weight(1f).testTag("staff_barcode_input"),
                        singleLine = true,
                        trailingIcon = {
                            if (inputBarcodeId.isNotEmpty()) {
                                IconButton(
                                    onClick = { inputBarcodeId = "" },
                                    modifier = Modifier.minTouchTarget()
                                ) {
                                    Icon(Icons.Default.Clear, "Clear")
                                }
                            }
                        }
                    )

                    if (isTablet) {
                        Surface(
                            onClick = { showStaffCameraScanner = true },
                            shape = CircleShape,
                            color = colorScheme.primary,
                            modifier = Modifier
                                .minTouchTarget()
                                .testTag("staff_barcode_scan_button")
                        ) {
                            Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan with Camera", tint = colorScheme.onPrimary)
                            }
                        }
                    }
                }

                if (showStaffCameraScanner && isTablet) {
                    BarcodeScannerDialog(
                        title = "Scan Staff Badge Barcode",
                        instruction = "Scan the staff numeric badge serial or QR code to register their account badge ID.",
                        onBarcodeScanned = { code ->
                            inputBarcodeId = code
                            showStaffCameraScanner = false
                            tactile.perform(TactileHapticRole.ScanSuccess)
                            ScannerAudioHelper.playScanBeep("AdminCrudDialogs")
                        },
                        onDismiss = { showStaffCameraScanner = false }
                    )
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Privilege Role:",
                        style = HyperOsTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        HeroChip(
                            text = "Admin",
                            variant = if (inputRole == "ADMIN") HeroChipVariant.Solid else HeroChipVariant.Flat,
                            color = if (inputRole == "ADMIN") HeroColor.Primary else HeroColor.Default,
                            onClick = { inputRole = "ADMIN" },
                            modifier = Modifier.testTag("role_chip_admin")
                        )
                        HeroChip(
                            text = "Cashier",
                            variant = if (inputRole == "CASHIER") HeroChipVariant.Solid else HeroChipVariant.Flat,
                            color = if (inputRole == "CASHIER") HeroColor.Primary else HeroColor.Default,
                            onClick = { inputRole = "CASHIER" },
                            modifier = Modifier.testTag("role_chip_cashier")
                        )
                        HeroChip(
                            text = "Inventory",
                            variant = if (inputRole == "INVENTORY") HeroChipVariant.Solid else HeroChipVariant.Flat,
                            color = if (inputRole == "INVENTORY") HeroColor.Primary else HeroColor.Default,
                            onClick = { inputRole = "INVENTORY" },
                            modifier = Modifier.testTag("role_chip_inventory")
                        )
                    }
                }

                if (inputRole == "INVENTORY") {
                    Surface(
                        shape = HyperOsSquircleShape(12.dp),
                        color = colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, colorScheme.tertiary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = "Admin Certified Inventory Role",
                                    style = HyperOsTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Authorized by Administrator. Grants inventory auditing, price checks, and Quick Share sync.",
                                    style = HyperOsTheme.typography.bodySmall,
                                    color = colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}
